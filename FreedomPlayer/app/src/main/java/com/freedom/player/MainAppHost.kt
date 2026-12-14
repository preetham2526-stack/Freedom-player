package com.freedom.player

import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.data.BrowserStartupPrefs
import com.freedom.player.core.data.MediaLibraryStore
import com.freedom.player.core.data.ResumePreference
import com.freedom.player.core.data.SmartResume
import com.freedom.player.core.data.WatchState
import com.freedom.player.core.data.isNetworkPath
import com.freedom.player.core.network.fcast.FCastController
import com.freedom.player.core.network.fcast.FCastReceiverManager
import com.freedom.player.core.network.youtube.YouTubeExtractorService
import com.freedom.player.core.network.youtube.YouTubeResolvedVideo
import com.freedom.player.core.network.youtube.YouTubeSessionStore
import com.freedom.player.core.network.youtube.YouTubeUrlParser
import com.freedom.player.core.ui.components.IncomingCastBanner
import com.freedom.player.core.playback.MpvInitializer
import com.freedom.player.core.ui.FreedomTheme
import com.freedom.player.core.ui.contrastTextOn
import com.freedom.player.core.ui.components.StartupSplashScreen
import com.freedom.player.core.ui.getFreedomColors
import com.freedom.player.core.ui.settings.SettingsScreen
import com.freedom.player.feature.browser.BrowserScreenV2
import com.freedom.player.feature.browser.BrowserYouTubeMiniPlayer
import com.freedom.player.feature.browser.MediaFolder
import com.freedom.player.feature.browser.MediaStoreRepository
import com.freedom.player.feature.browser.StoragePermissionHelper
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.freedom.player.core.playback.FreedomVideoSurface
import com.freedom.player.core.playback.NativeThumbnailer
import com.freedom.player.feature.browser.ThumbnailEngine
import com.freedom.player.feature.player.PlayerScreen
import com.freedom.player.feature.player.SmartResumeDialog
import com.freedom.player.feature.player.InPlayerResumeCard
import com.freedom.player.feature.player.ResumeCandidate
import com.freedom.player.feature.player.MediaPlaybackService
import com.freedom.player.feature.player.miniplayer.NewPipeSlidingPlayerHost
import com.freedom.player.feature.player.miniplayer.SlidingPlayerStage
import com.freedom.player.feature.player.miniplayer.SlidingPlayerState
import com.freedom.player.feature.player.miniplayer.rememberSlidingPlayerState
import com.freedom.player.feature.networkstorage.NetworkStorageManager
import `is`.xyz.mpv.MPVLib
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ActiveMiniPlayerInfo(
    val title: String,
    val path: String,
    val positionMs: Long,
    val durationMs: Long
)

data class ActivePlayerParams(
    val videoTitle: String,
    val videoPath: String,
    val startPositionMs: Long = 0L,
    val startInPortrait: Boolean = false,
    val startInYouTubePortrait: Boolean = false,
    val expandToken: Int = 0,
    val externalSubtitleUrls: List<String> = emptyList(),
    val activeSubtitleTrack: Int? = null,
    val activeSubtitlePath: String? = null,
    val startPaused: Boolean = false,
    val mediaId: Long = -1L,
    val dateModifiedMs: Long = 0L,
    val sessionId: Long = System.currentTimeMillis(),
    val trackSwitchToken: Long = System.currentTimeMillis(),
    val preserveWatchHistory: Boolean = false,
    val bookmarkSeekToken: Long = 0L,
    val initialResumeWatchState: WatchState? = null
)

/**
 * Pre-loaded startup state computed on Dispatchers.IO in parallel with MainActivity.onCreate.
 */
data class StartupSnapshot(
    val appSettings: AppSettings,
    val folders: List<MediaFolder>,
    val browserPrefs: BrowserStartupPrefs
)

/**
 * Root Composable host managing screen navigation, theme tokens, system insets,
 * storage permissions, and top-level playback orchestration.
 */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@Composable
fun MainAppHost(
    initialScreen: Screen,
    isExternalFromIntent: Boolean,
    externalIntentState: State<Intent?>,
    onClearExternalIntent: () -> Unit,
    mediaRepo: MediaStoreRepository,
    mediaStore: MediaLibraryStore,
    startupSnapshotDeferred: kotlinx.coroutines.Deferred<StartupSnapshot>? = null,
    onSetResultAndFinish: (Int, Intent?) -> Unit,
    onFinish: () -> Unit,
    callingActivityExists: Boolean
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val window = activity?.window

    val completedSnapshot = remember(startupSnapshotDeferred) {
        if (startupSnapshotDeferred != null && startupSnapshotDeferred.isCompleted) {
            runCatching { startupSnapshotDeferred.getCompleted() }.getOrNull()
        } else {
            null
        }
    }

    var startupReady by remember { mutableStateOf(isExternalFromIntent || completedSnapshot != null) }
    var appSettings by remember {
        mutableStateOf(
            when {
                completedSnapshot != null -> completedSnapshot.appSettings
                isExternalFromIntent -> mediaStore.getInitialAppSettings()
                else -> AppSettings()
            }
        )
    }
    var folders by remember {
        mutableStateOf(
            when {
                completedSnapshot != null -> completedSnapshot.folders
                isExternalFromIntent -> mediaRepo.getFastFolders()
                else -> emptyList()
            }
        )
    }
    var browserStartupPrefs by remember {
        mutableStateOf(completedSnapshot?.browserPrefs)
    }
    var pendingRemoteIntent by remember { mutableStateOf<PendingRemoteIntent?>(null) }

    LaunchedEffect(Unit) {
        if (!startupReady) {
            val snapshot = if (startupSnapshotDeferred != null) {
                startupSnapshotDeferred.await()
            } else {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    val loadedSettings = mediaStore.getInitialAppSettings()
                    val loadedFolders = mediaRepo.getFastFolders()
                    val loadedPrefs = mediaStore.getBrowserStartupPrefsSync()
                    StartupSnapshot(loadedSettings, loadedFolders, loadedPrefs)
                }
            }
            appSettings = snapshot.appSettings
            folders = snapshot.folders
            browserStartupPrefs = snapshot.browserPrefs
            com.freedom.player.core.network.NetworkPrivacyGate.setPrivacyMode(snapshot.appSettings.privacyMode)
            startupReady = true
        }
    }

    if (!startupReady) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0D1117))
        )
        return
    }

    LaunchedEffect(appSettings.privacyMode) {
        com.freedom.player.core.network.NetworkPrivacyGate.setPrivacyMode(appSettings.privacyMode)
    }

    FreedomTheme(
        themeKey = appSettings.appTheme,
        customAccentHex = appSettings.customAccentColorHex,
        customFolderColorHex = appSettings.customFolderColorHex,
        customVolumeColorHex = appSettings.customVolumeColorHex,
        customBrightnessColorHex = appSettings.customBrightnessColorHex,
        customBadgeHex = appSettings.customBadgeColorHex
    ) {
        val defaultHaptic = LocalHapticFeedback.current
        val effectiveHaptic = remember(appSettings.hapticFeedback, defaultHaptic) {
            if (appSettings.hapticFeedback) defaultHaptic
            else object : HapticFeedback {
                override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) = Unit
            }
        }
        SideEffect {
            com.freedom.player.core.ui.components.TactileHaptics.isEnabled = appSettings.hapticFeedback
        }
        CompositionLocalProvider(LocalHapticFeedback provides effectiveHaptic) {
        var currentScreen by remember { mutableStateOf(initialScreen) }
        val scope = rememberCoroutineScope()
        var activePlayerParams by remember { mutableStateOf<ActivePlayerParams?>(null) }
        var pendingMiniplayerResume by remember { mutableStateOf<ResumeCandidate?>(null) }
        val slidingPlayerState = rememberSlidingPlayerState(
            initialStage = SlidingPlayerStage.HIDDEN,
            onDismiss = {
                val target = activePlayerParams
                activePlayerParams = null
                pendingMiniplayerResume = null
                if (target != null && !target.preserveWatchHistory && !target.videoPath.startsWith("http://") && !target.videoPath.startsWith("https://")) {
                    scope.launch {
                        mediaStore.setLastPlayed(target.videoPath, target.videoTitle)
                    }
                }
                runCatching { MPVLib.command(arrayOf("stop")) }
                MediaPlaybackService.stop(context)
            }
        )
        var isBottomNavVisible by remember { mutableStateOf(true) }
        val currentColors = getFreedomColors(
            appSettings.appTheme,
            appSettings.customAccentColorHex,
            appSettings.customFolderColorHex,
            appSettings.customVolumeColorHex,
            appSettings.customBrightnessColorHex
        )

        val isPlayerExpanded = activePlayerParams != null &&
            slidingPlayerState.stage != SlidingPlayerStage.COLLAPSED &&
            slidingPlayerState.stage != SlidingPlayerStage.HIDDEN
        val isMiniPlayerVisible = activePlayerParams != null &&
            slidingPlayerState.stage == SlidingPlayerStage.COLLAPSED
        val showChromeNav = currentScreen is Screen.Browser && isBottomNavVisible && !isPlayerExpanded

        LaunchedEffect(
            currentScreen,
            appSettings.appTheme,
            currentColors.chromeSurface,
            currentColors.background,
            isBottomNavVisible,
            isPlayerExpanded,
            activePlayerParams?.sessionId
        ) {
            if (currentScreen !is Screen.Player && !isPlayerExpanded && window != null) {
                window.navigationBarColor = when {
                    currentScreen is Screen.Resume -> android.graphics.Color.BLACK
                    showChromeNav -> currentColors.chromeSurface.toArgb()
                    else -> currentColors.background.toArgb()
                }
                window.statusBarColor = android.graphics.Color.TRANSPARENT
                val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                insetsController.isAppearanceLightNavigationBars = (appSettings.appTheme == "light" && currentScreen !is Screen.Resume)
                insetsController.isAppearanceLightStatusBars = (appSettings.appTheme == "light")
            }
        }

        LaunchedEffect(appSettings.displayRefreshRateMode) {
            if (window == null) return@LaunchedEffect
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val modes = activity.display?.supportedModes ?: emptyArray()
                    val targetModeId = when (appSettings.displayRefreshRateMode) {
                        "high" -> modes.maxByOrNull { it.refreshRate }?.takeIf { it.refreshRate > 60f }?.modeId ?: 0
                        "low" -> modes.firstOrNull { it.refreshRate in 59f..61f }?.modeId ?: 0
                        else -> 0
                    }
                    window.attributes = window.attributes.apply {
                        preferredDisplayModeId = targetModeId
                    }
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    val targetRate = when (appSettings.displayRefreshRateMode) {
                        "high" -> 120f
                        "low" -> 60f
                        else -> 0f
                    }
                    window.attributes = window.attributes.apply {
                        preferredRefreshRate = targetRate
                    }
                }
            } catch (e: Exception) {
                android.util.Log.w("MainAppHost", "Failed to apply refresh rate mode: ${appSettings.displayRefreshRateMode}", e)
            }
        }

        var isFirstScreenLaunch by remember { mutableStateOf(true) }
        LaunchedEffect(currentScreen, activePlayerParams, slidingPlayerState.progress) {
            ThumbnailEngine.isPlayerActive = (activePlayerParams != null && slidingPlayerState.progress < 0.95f)
            if (currentScreen is Screen.Browser && (activePlayerParams == null || slidingPlayerState.isCollapsed)) {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                if (isFirstScreenLaunch) {
                    isFirstScreenLaunch = false
                } else {
                    appSettings = mediaStore.getAppSettings()
                }
            }
        }

        LaunchedEffect(Unit) {
            if (initialScreen is Screen.Player) {
                val targetPath = initialScreen.videoPath
                if (targetPath != null) {
                    activePlayerParams = ActivePlayerParams(
                        videoTitle = initialScreen.videoTitle,
                        videoPath = targetPath,
                        startPositionMs = initialScreen.startPositionMs,
                        startInPortrait = initialScreen.startInPortrait,
                        startInYouTubePortrait = initialScreen.startInYouTubePortrait,
                        externalSubtitleUrls = initialScreen.externalSubtitleUrls,
                        activeSubtitleTrack = initialScreen.activeSubtitleTrack,
                        activeSubtitlePath = initialScreen.activeSubtitlePath,
                        startPaused = initialScreen.startPaused,
                        mediaId = initialScreen.mediaId,
                        dateModifiedMs = initialScreen.dateModifiedMs
                    )
                    slidingPlayerState.expandImmediate()
                    currentScreen = Screen.Browser
                }
            }
        }

        var hasPermission by remember { mutableStateOf(StoragePermissionHelper.hasStoragePermission(context)) }
        var showOnboardingTour by remember {
            mutableStateOf(!isExternalFromIntent && !(browserStartupPrefs?.hasCompletedOnboarding ?: mediaStore.hasCompletedOnboarding()))
        }
        var isOnboardingReplay by remember { mutableStateOf(false) }
        var hasNotificationPermission by remember {
            mutableStateOf(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    androidx.core.content.ContextCompat.checkSelfPermission(
                        context,
                        android.Manifest.permission.POST_NOTIFICATIONS
                    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                } else true
            )
        }
        val notificationPermissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { granted ->
            hasNotificationPermission = granted
        }
        var previousScreenBeforeSettings by remember { mutableStateOf<Screen?>(null) }
        var showSplash by remember { mutableStateOf(appSettings.showStartupAnimation && !isExternalFromIntent) }
        var isExternalLaunch by remember { mutableStateOf(isExternalFromIntent) }

        fun returnFromSettings() {
            val target = previousScreenBeforeSettings ?: Screen.Browser
            previousScreenBeforeSettings = null
            if (target is Screen.Browser && (activePlayerParams == null || slidingPlayerState.isCollapsed)) {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
            currentScreen = target
        }

        BackHandler(enabled = currentScreen is Screen.Settings || currentScreen is Screen.Resume) {
            if (currentScreen is Screen.Settings) {
                returnFromSettings()
            } else {
                currentScreen = Screen.Browser
            }
        }

        val permissionLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { isGranted ->
            hasPermission = isGranted
        }

        LaunchedEffect(hasPermission, currentScreen, showOnboardingTour) {
            if (hasPermission) {
                if (folders.isNotEmpty()) {
                    kotlinx.coroutines.delay(250)
                }
                val fresh = mediaRepo.getFoldersWithVideos()
                if (fresh != folders) {
                    folders = fresh
                }
            } else if (currentScreen is Screen.Browser && !showOnboardingTour) {
                permissionLauncher.launch(StoragePermissionHelper.getRequiredRuntimePermission())
            }
        }

        val lifecycleOwner = LocalLifecycleOwner.current
        val shouldEnableCastReceiver = appSettings.fcastReceiverEnabled &&
            !appSettings.privacyMode &&
            com.freedom.player.core.network.NetworkPrivacyGate.isAllowed()
        var castController by remember { mutableStateOf<FCastController?>(null) }
        var castReceiverManager by remember { mutableStateOf<FCastReceiverManager?>(null) }
        LaunchedEffect(activePlayerParams != null, currentScreen is Screen.Player) {
            if ((activePlayerParams != null || currentScreen is Screen.Player) && castController == null) {
                castController = FCastController(context.applicationContext)
            }
        }
        val incomingCastRequest = castReceiverManager?.incomingRequest?.collectAsState()?.value
        val isHubVisible = castReceiverManager?.isHubVisible?.collectAsState()?.value ?: false
        val activeCastSession = castReceiverManager?.activeSession?.collectAsState()?.value

        var skipInitialOnStart by remember { mutableStateOf(true) }
        var skipInitialOnResume by remember { mutableStateOf(true) }
        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> {
                        val isColdOnStart = skipInitialOnStart
                        skipInitialOnStart = false
                        scope.launch {
                            val latest = if (isColdOnStart) {
                                appSettings
                            } else {
                                withContext(Dispatchers.IO) { mediaStore.getAppSettings() }
                            }
                            if (latest != appSettings) {
                                appSettings = latest
                            }
                            if (latest.fcastReceiverEnabled && !latest.privacyMode && com.freedom.player.core.network.NetworkPrivacyGate.isAllowed()) {
                                val mgr = castReceiverManager ?: FCastReceiverManager.getInstance(context.applicationContext).also {
                                    castReceiverManager = it
                                }
                                mgr.startListening(latest.fcastDeviceName)
                            }
                        }
                    }
                    Lifecycle.Event.ON_STOP -> {
                        // If receiver is disabled or background listen is disabled and no active streaming session is running, release receiver
                        if ((!appSettings.fcastReceiverEnabled || !appSettings.fcastReceiverBackground) && castReceiverManager?.activeSession?.value == null) {
                            castReceiverManager?.stopListening()
                        }
                    }
                    Lifecycle.Event.ON_RESUME -> {
                        val isColdOnResume = skipInitialOnResume
                        skipInitialOnResume = false
                        val granted = StoragePermissionHelper.hasStoragePermission(context)
                        if (granted != hasPermission) {
                            hasPermission = granted
                        } else if (!isColdOnResume && granted && currentScreen is Screen.Browser) {
                            scope.launch(Dispatchers.IO) {
                                val refreshed = mediaRepo.getFoldersWithVideos()
                                withContext(Dispatchers.Main) {
                                    folders = refreshed
                                }
                            }
                        }
                        if (currentScreen is Screen.Player && MediaPlaybackService.isServiceRunning) {
                            val activePath = MediaPlaybackService.currentVideoPath
                            val activeTitle = MediaPlaybackService.currentVideoTitle
                            val curPlayer = currentScreen as Screen.Player
                            if (!activePath.isNullOrBlank() && curPlayer.videoPath != activePath) {
                                val livePos = ((MPVLib.getPropertyDouble("time-pos") ?: 0.0) * 1000.0).toLong()
                                currentScreen = curPlayer.copy(
                                    videoTitle = activeTitle,
                                    videoPath = activePath,
                                    startPositionMs = livePos
                                )
                            }
                        }
                    }
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }

        LaunchedEffect(mediaStore) {
            mediaStore.appSettingsEvents.collect { latest ->
                if (latest != appSettings) {
                    appSettings = latest
                }
            }
        }

        LaunchedEffect(shouldEnableCastReceiver, appSettings.fcastReceiverBackground, appSettings.fcastDeviceName) {
            if (!shouldEnableCastReceiver) {
                FCastReceiverService.stop(context.applicationContext)
                castReceiverManager?.stopListening()
            } else {
                val mgr = castReceiverManager ?: FCastReceiverManager.getInstance(context.applicationContext).also {
                    castReceiverManager = it
                }
                if (appSettings.fcastReceiverBackground) {
                    FCastReceiverService.start(context.applicationContext)
                } else {
                    FCastReceiverService.stop(context.applicationContext)
                    mgr.startListening(appSettings.fcastDeviceName)
                }
            }
        }
        val networkStorageManager = remember { NetworkStorageManager.getInstance(context.applicationContext) }
        fun registerYouTubeStreamMappings(resolved: YouTubeResolvedVideo) {
            networkStorageManager.registerStreamMapping(
                streamUri = resolved.canonicalUrl,
                serverId = "youtube",
                remotePath = resolved.canonicalUrl,
                title = resolved.title
            )
            resolved.qualities.forEach { q ->
                networkStorageManager.registerStreamMapping(
                    streamUri = q.videoUrl,
                    serverId = "youtube",
                    remotePath = resolved.canonicalUrl,
                    title = resolved.title
                )
            }
        }
        val livePrivacyMode by com.freedom.player.core.network.NetworkPrivacyGate.isPrivacyMode.collectAsState()
        LaunchedEffect(appSettings.privacyMode, livePrivacyMode) {
            val privacyActive = appSettings.privacyMode || livePrivacyMode
            if (privacyActive) {
                castController?.stopCasting()
                networkStorageManager.stopActiveLoopbackServers()
                com.freedom.player.core.network.youtube.YouTubeDownloaderService.cancelAllDownloads(context)
                YouTubeSessionStore.clear()
                val activePath = activePlayerParams?.videoPath ?: (currentScreen as? Screen.Player)?.videoPath
                if (activePath != null && com.freedom.player.core.network.NetworkPrivacyGate.isRemoteUri(activePath)) {
                    runCatching {
                        MPVLib.setOptionString("network", "no")
                        MPVLib.setOptionString("demuxer-lavf-o", "protocol_whitelist=file,content,fd,archive")
                        MPVLib.command(arrayOf("stop"))
                    }
                    activePlayerParams = null
                    if (currentScreen is Screen.Player) {
                        currentScreen = Screen.Browser
                    }
                }
            } else if (MpvInitializer.isReady()) {
                runCatching {
                    MPVLib.setOptionString("network", "yes")
                    MPVLib.setOptionString("demuxer-lavf-o", "")
                    MPVLib.setOptionString("tls-verify", "no")
                    MPVLib.setOptionString("user-agent", "FreedomPlayer")
                }
            }
        }
        DisposableEffect(castController) {
            val controller = castController
            onDispose {
                controller?.release()
            }
        }

        fun playVideo(
            title: String,
            path: String?,
            startInPortrait: Boolean = false,
            startInYouTubePortrait: Boolean = false,
            forcePlay: Boolean = false,
            mediaId: Long = -1L,
            dateModifiedMs: Long = 0L,
            explicitStartPositionMs: Long? = null,
            preserveWatchHistory: Boolean = false
        ) {
            if (path == null) return
            if ((appSettings.privacyMode || !com.freedom.player.core.network.NetworkPrivacyGate.isAllowed()) &&
                com.freedom.player.core.network.NetworkPrivacyGate.isRemoteUri(path)
            ) {
                android.widget.Toast.makeText(
                    context,
                    "Blocked: Privacy Mode is active 🔒",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
                return
            }
            if (YouTubeUrlParser.isYouTubeUrl(path)) {
                val cachedSession = YouTubeSessionStore.getSession(path)
                val cachedQuality = cachedSession?.activeQuality
                if (cachedSession != null && !cachedSession.isExpired() && cachedQuality != null) {
                    registerYouTubeStreamMappings(cachedSession.resolved)
                    playVideo(
                        title = cachedSession.resolved.title,
                        path = cachedQuality.videoUrl,
                        startInPortrait = true,
                        startInYouTubePortrait = true,
                        forcePlay = forcePlay,
                        mediaId = mediaId,
                        dateModifiedMs = dateModifiedMs,
                        explicitStartPositionMs = explicitStartPositionMs,
                        preserveWatchHistory = preserveWatchHistory
                    )
                    return
                }
                android.widget.Toast.makeText(
                    context,
                    "Extracting YouTube stream...",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
                scope.launch {
                    val res = YouTubeExtractorService.resolveVideo(
                        urlOrId = path,
                        preferredMaxHeight = appSettings.youtubeDefaultQualityHeight,
                        preferredCodec = appSettings.youtubePreferredCodec
                    )
                    res.onSuccess { resolved ->
                        val session = YouTubeSessionStore.registerResolvedVideo(resolved)
                        registerYouTubeStreamMappings(resolved)
                        val q = session.activeQuality
                        if (q != null) {
                            playVideo(
                                title = resolved.title,
                                path = q.videoUrl,
                                startInPortrait = true,
                                startInYouTubePortrait = true,
                                forcePlay = forcePlay,
                                mediaId = mediaId,
                                dateModifiedMs = dateModifiedMs,
                                explicitStartPositionMs = explicitStartPositionMs,
                                preserveWatchHistory = preserveWatchHistory
                            )
                        }
                    }.onFailure { err ->
                        android.widget.Toast.makeText(
                            context,
                            err.message ?: "Failed to load YouTube video",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                }
                return
            }
            MpvInitializer.ensureInitialized(context.applicationContext)
            isExternalLaunch = false
            scope.launch {
                val ytSession = YouTubeSessionStore.getSession(path)
                val watchKey = ytSession?.let { "yt:${it.resolved.videoId}" } ?: path
                val watchState = mediaStore.getWatchState(watchKey)
                val currentSettings = mediaStore.getAppSettings()
                val isNetwork = isNetworkPath(path)
                val networkSubs = if (isNetwork) networkStorageManager.consumeStreamSubtitles(path) else emptyList()
                suspend fun recordStart(durMs: Long) {
                    if (preserveWatchHistory) return
                    if (isNetwork) {
                        val effectiveDurMs = if (durMs > 0L) durMs else (ytSession?.resolved?.durationMs ?: 0L)
                        networkStorageManager.recordPlaybackStartedForUri(path, effectiveDurMs)
                    } else {
                        mediaStore.recordPlaybackStart(path, title, durMs)
                    }
                }

                val isMini = slidingPlayerState.isCollapsed && activePlayerParams != null
                if (isMini) {
                    val cur = activePlayerParams!!
                    if (explicitStartPositionMs != null) {
                        recordStart(watchState?.durationMs ?: 0L)
                        activePlayerParams = cur.copy(
                            videoTitle = title,
                            videoPath = path,
                            startPositionMs = explicitStartPositionMs,
                            startInPortrait = true,
                            startInYouTubePortrait = true,
                            mediaId = mediaId,
                            dateModifiedMs = dateModifiedMs,
                            trackSwitchToken = System.currentTimeMillis(),
                            preserveWatchHistory = preserveWatchHistory,
                            bookmarkSeekToken = 0L
                        )
                        currentScreen = Screen.Browser
                    } else if (forcePlay) {
                        recordStart(watchState?.durationMs ?: 0L)
                        val resumePos = if (watchState != null && !watchState.isFinished) watchState.positionMs else 0L
                        activePlayerParams = cur.copy(
                            videoTitle = title,
                            videoPath = path,
                            startPositionMs = resumePos,
                            startInPortrait = true,
                            startInYouTubePortrait = true,
                            mediaId = mediaId,
                            dateModifiedMs = dateModifiedMs,
                            trackSwitchToken = System.currentTimeMillis(),
                            preserveWatchHistory = preserveWatchHistory,
                            bookmarkSeekToken = 0L
                        )
                        currentScreen = Screen.Browser
                    } else {
                        when (val decision = SmartResume.decide(watchState, currentSettings.resumePlaybackMode)) {
                            is SmartResume.Decision.StartFresh -> {
                                recordStart(0L)
                                activePlayerParams = cur.copy(
                                    videoTitle = title,
                                    videoPath = path,
                                    startPositionMs = 0L,
                                    startInPortrait = true,
                                    startInYouTubePortrait = true,
                                    mediaId = mediaId,
                                    dateModifiedMs = dateModifiedMs,
                                    trackSwitchToken = System.currentTimeMillis(),
                                    preserveWatchHistory = preserveWatchHistory,
                                    bookmarkSeekToken = 0L,
                                    initialResumeWatchState = null
                                )
                                currentScreen = Screen.Browser
                            }
                            is SmartResume.Decision.ResumeAutomatically -> {
                                recordStart(decision.watchState.durationMs)
                                activePlayerParams = cur.copy(
                                    videoTitle = title,
                                    videoPath = path,
                                    startPositionMs = decision.watchState.positionMs,
                                    startInPortrait = true,
                                    startInYouTubePortrait = true,
                                    mediaId = mediaId,
                                    dateModifiedMs = dateModifiedMs,
                                    trackSwitchToken = System.currentTimeMillis(),
                                    preserveWatchHistory = preserveWatchHistory,
                                    bookmarkSeekToken = 0L,
                                    initialResumeWatchState = null
                                )
                                currentScreen = Screen.Browser
                            }
                            is SmartResume.Decision.Ask -> {
                                pendingMiniplayerResume = ResumeCandidate(path, title, decision.watchState, mediaId = mediaId, dateModifiedMs = dateModifiedMs)
                            }
                        }
                    }
                } else {
                    val targetOrientation = if (startInPortrait) {
                        ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    } else {
                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    }
                    if (explicitStartPositionMs != null) {
                        recordStart(watchState?.durationMs ?: 0L)
                        activity?.requestedOrientation = targetOrientation
                        activePlayerParams = ActivePlayerParams(
                            videoTitle = title,
                            videoPath = path,
                            startPositionMs = explicitStartPositionMs,
                            startInPortrait = startInPortrait,
                            startInYouTubePortrait = startInYouTubePortrait,
                            mediaId = mediaId,
                            dateModifiedMs = dateModifiedMs,
                            preserveWatchHistory = preserveWatchHistory
                        )
                        slidingPlayerState.expandImmediate()
                        currentScreen = Screen.Browser
                    } else if (forcePlay) {
                        recordStart(watchState?.durationMs ?: 0L)
                        val resumePos = if (watchState != null && !watchState.isFinished) watchState.positionMs else 0L
                        activity?.requestedOrientation = targetOrientation
                        activePlayerParams = ActivePlayerParams(
                            videoTitle = title,
                            videoPath = path,
                            startPositionMs = resumePos,
                            startInPortrait = startInPortrait,
                            startInYouTubePortrait = startInYouTubePortrait,
                            mediaId = mediaId,
                            dateModifiedMs = dateModifiedMs
                        )
                        slidingPlayerState.expandImmediate()
                        currentScreen = Screen.Browser
                    } else {
                        when (val decision = SmartResume.decide(watchState, currentSettings.resumePlaybackMode)) {
                            is SmartResume.Decision.StartFresh -> {
                                recordStart(0L)
                                activity?.requestedOrientation = targetOrientation
                                activePlayerParams = ActivePlayerParams(
                                    videoTitle = title,
                                    videoPath = path,
                                    startPositionMs = 0L,
                                    startInPortrait = startInPortrait,
                                    startInYouTubePortrait = startInYouTubePortrait,
                                    mediaId = mediaId,
                                    dateModifiedMs = dateModifiedMs,
                                    externalSubtitleUrls = networkSubs
                                )
                                slidingPlayerState.expandImmediate()
                                currentScreen = Screen.Browser
                            }
                            is SmartResume.Decision.ResumeAutomatically -> {
                                recordStart(decision.watchState.durationMs)
                                activity?.requestedOrientation = targetOrientation
                                activePlayerParams = ActivePlayerParams(
                                    videoTitle = title,
                                    videoPath = path,
                                    startPositionMs = decision.watchState.positionMs,
                                    startInPortrait = startInPortrait,
                                    startInYouTubePortrait = startInYouTubePortrait,
                                    mediaId = mediaId,
                                    dateModifiedMs = dateModifiedMs,
                                    externalSubtitleUrls = networkSubs
                                )
                                slidingPlayerState.expandImmediate()
                                currentScreen = Screen.Browser
                            }
                            is SmartResume.Decision.Ask -> {
                                currentScreen = Screen.Resume(
                                    title = title,
                                    path = path,
                                    watchState = decision.watchState,
                                    inPortrait = startInPortrait,
                                    inYouTubePortrait = startInYouTubePortrait
                                )
                            }
                        }
                    }
                }
            }
        }

        LaunchedEffect(activeCastSession) {
            val session = activeCastSession ?: return@LaunchedEffect
            val cur = activePlayerParams
            if (cur != null && cur.videoPath == session.mediaUrl) {
                return@LaunchedEffect
            }
            playVideo(
                title = session.videoTitle,
                path = session.mediaUrl,
                forcePlay = true
            )
        }

        val playlistNavigator = remember(context, mediaStore, mediaRepo, scope) {
            PlaylistNavigator(
                context = context,
                mediaStore = mediaStore,
                mediaRepo = mediaRepo,
                scope = scope,
                onPlayVideo = { title, path, inPortrait, inYouTubePortrait, forcePlay ->
                    val cur = activePlayerParams
                    if (cur != null && !slidingPlayerState.isCollapsed) {
                        MpvInitializer.ensureInitialized(context.applicationContext)
                        isExternalLaunch = false
                        scope.launch {
                            val ytSession = YouTubeSessionStore.getSession(path)
                val watchKey = ytSession?.let { "yt:${it.resolved.videoId}" } ?: path
                val watchState = mediaStore.getWatchState(watchKey)
                            val currentSettings = mediaStore.getAppSettings()
                            val isNetwork = isNetworkPath(path)
                            val networkSubs = if (isNetwork) networkStorageManager.consumeStreamSubtitles(path) else emptyList()
                            suspend fun recordStart(durMs: Long) {
                                if (isNetwork) {
                                    networkStorageManager.recordPlaybackStartedForUri(path, durMs)
                                } else {
                                    mediaStore.recordPlaybackStart(path, title, durMs)
                                }
                            }
                            if (forcePlay) {
                                recordStart(watchState?.durationMs ?: 0L)
                                val resumePos = if (watchState != null && !watchState.isFinished) watchState.positionMs else 0L
                                activePlayerParams = cur.copy(
                                    videoTitle = title,
                                    videoPath = path,
                                    startPositionMs = resumePos,
                                    startInPortrait = inPortrait,
                                    startInYouTubePortrait = inYouTubePortrait,
                                    externalSubtitleUrls = networkSubs,
                                    trackSwitchToken = System.currentTimeMillis(),
                                    preserveWatchHistory = false,
                                    bookmarkSeekToken = 0L,
                                    initialResumeWatchState = null
                                )
                            } else {
                                when (val decision = SmartResume.decide(watchState, currentSettings.resumePlaybackMode)) {
                                    is SmartResume.Decision.StartFresh -> {
                                        recordStart(0L)
                                        activePlayerParams = cur.copy(
                                            videoTitle = title,
                                            videoPath = path,
                                            startPositionMs = 0L,
                                            startInPortrait = inPortrait,
                                            startInYouTubePortrait = inYouTubePortrait,
                                            externalSubtitleUrls = networkSubs,
                                            trackSwitchToken = System.currentTimeMillis(),
                                            preserveWatchHistory = false,
                                            bookmarkSeekToken = 0L,
                                            initialResumeWatchState = null
                                        )
                                    }
                                    is SmartResume.Decision.ResumeAutomatically -> {
                                        recordStart(decision.watchState.durationMs)
                                        activePlayerParams = cur.copy(
                                            videoTitle = title,
                                            videoPath = path,
                                            startPositionMs = decision.watchState.positionMs,
                                            startInPortrait = inPortrait,
                                            startInYouTubePortrait = inYouTubePortrait,
                                            externalSubtitleUrls = networkSubs,
                                            trackSwitchToken = System.currentTimeMillis(),
                                            preserveWatchHistory = false,
                                            bookmarkSeekToken = 0L,
                                            initialResumeWatchState = null
                                        )
                                    }
                                    is SmartResume.Decision.Ask -> {
                                        runCatching { MPVLib.command(arrayOf("stop")) }
                                        activePlayerParams = cur.copy(
                                            videoTitle = title,
                                            videoPath = path,
                                            startPositionMs = 0L,
                                            startInPortrait = inPortrait,
                                            startInYouTubePortrait = inYouTubePortrait,
                                            externalSubtitleUrls = networkSubs,
                                            trackSwitchToken = System.currentTimeMillis(),
                                            preserveWatchHistory = false,
                                            bookmarkSeekToken = 0L,
                                            initialResumeWatchState = decision.watchState
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        playVideo(title, path, startInPortrait = inPortrait, startInYouTubePortrait = inYouTubePortrait, forcePlay = forcePlay)
                    }
                },
                onReturnToBrowser = {
                    activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    runCatching { MPVLib.command(arrayOf("stop")) }
                    MediaPlaybackService.stop(context)
                    slidingPlayerState.dismiss()
                    castReceiverManager?.endActiveSession()
                    activePlayerParams = null
                    currentScreen = Screen.Browser
                }
            )
        }

        DisposableEffect(playlistNavigator) {
            MediaPlaybackService.playlistBridge = playlistNavigator
            onDispose {
                if (MediaPlaybackService.playlistBridge == playlistNavigator) {
                    MediaPlaybackService.playlistBridge = null
                }
            }
        }

        LaunchedEffect(externalIntentState.value) {
            val incoming = externalIntentState.value
            val sharedYtUrl = MediaIntentResolver.extractShareUrl(incoming)
            val isView = incoming?.action == Intent.ACTION_VIEW && incoming.data != null
            if (isView || sharedYtUrl != null) {
                isExternalLaunch = true
                val title = if (sharedYtUrl != null) "YouTube Video" else MediaIntentResolver.extractVideoTitle(context, incoming)
                val path = sharedYtUrl ?: MediaIntentResolver.resolveMediaUri(context, incoming!!.data!!)
                val startPos = MediaIntentResolver.extractStartPosition(incoming)
                val subs = MediaIntentResolver.extractSubtitleUrls(incoming)

                val isRemote = com.freedom.player.core.network.NetworkPrivacyGate.isRemoteUri(path)
                if (isRemote && appSettings.privacyMode) {
                    pendingRemoteIntent = PendingRemoteIntent(title, path, startPos, subs)
                } else if (YouTubeUrlParser.isYouTubeUrl(path)) {
                    playVideo(title, path, startInPortrait = true, startInYouTubePortrait = true, explicitStartPositionMs = startPos)
                } else {
                    activePlayerParams = ActivePlayerParams(title, path, startPos, externalSubtitleUrls = subs)
                    slidingPlayerState.expandImmediate()
                    currentScreen = Screen.Browser
                }
                onClearExternalIntent()
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            when (val screen = currentScreen) {
                is Screen.Browser -> {
                    val curParams = activePlayerParams
                    var livePosMs by remember(curParams?.videoPath) { mutableStateOf(curParams?.startPositionMs ?: 0L) }
                    var liveDurMs by remember(curParams?.videoPath) { mutableStateOf(0L) }
                    var isLivePlaying by remember(curParams?.videoPath) { mutableStateOf(true) }

                    LaunchedEffect(curParams?.videoPath) {
                        if (curParams?.videoPath != null) {
                            while (true) {
                                val paused = runCatching { MPVLib.getPropertyBoolean("pause") }.getOrNull()
                                if (paused != null) {
                                    isLivePlaying = !paused
                                }
                                val pos = runCatching { MPVLib.getPropertyDouble("time-pos") }.getOrNull()
                                if (pos != null && pos >= 0) {
                                    livePosMs = (pos * 1000.0).toLong()
                                }
                                val dur = runCatching { MPVLib.getPropertyDouble("duration") }.getOrNull()
                                if (dur != null && dur > 0) {
                                    liveDurMs = (dur * 1000.0).toLong()
                                }
                                delay(250)
                            }
                        }
                    }

                    val thumbBitmap by produceState<Bitmap?>(initialValue = null, key1 = curParams?.videoPath) {
                        value = null // Instantly clear previous video thumbnail on track switch
                        val path = curParams?.videoPath
                        if (path != null) {
                            val ytSession = YouTubeSessionStore.getSession(path)
                            if (ytSession != null) {
                                val thumbUrl = ytSession.resolved.thumbnailUrl
                                if (!thumbUrl.isNullOrBlank() && com.freedom.player.core.network.NetworkPrivacyGate.isAllowed()) {
                                    val bytes = YouTubeExtractorService.fetchThumbnailBytes(thumbUrl)
                                    val bmp = bytes?.let {
                                        kotlinx.coroutines.withContext(Dispatchers.Default) {
                                            runCatching { android.graphics.BitmapFactory.decodeByteArray(it, 0, it.size) }.getOrNull()
                                        }
                                    }
                                    if (bmp != null) {
                                        value = bmp
                                    }
                                }
                                return@produceState
                            }
                            if (isNetworkPath(path) || path.startsWith("yt:")) {
                                return@produceState
                            }
                            val cached = ThumbnailEngine.getCachedOrDisk(
                                context,
                                curParams.mediaId,
                                curParams.dateModifiedMs,
                                percent = appSettings.thumbnailFramePosition,
                                filePath = path
                            ) ?: ThumbnailEngine.getCachedOrDisk(
                                context,
                                curParams.mediaId,
                                curParams.dateModifiedMs,
                                percent = 0.15f,
                                filePath = path
                            )
                            if (cached != null) {
                                value = cached
                                return@produceState
                            }
                            val extracted = kotlinx.coroutines.withContext(Dispatchers.IO) {
                                if (NativeThumbnailer.isAvailable()) {
                                    NativeThumbnailer.extractFrame(
                                        filePath = path,
                                        percent = appSettings.thumbnailFramePosition,
                                        timeUs = 0L,
                                        width = 512,
                                        height = 288
                                    )
                                } else null
                            }
                            if (extracted != null && !ThumbnailEngine.isBlackFrame(extracted)) {
                                value = extracted
                            }
                        }
                    }

                    NewPipeSlidingPlayerHost(
                        state = slidingPlayerState,
                        videoTitle = curParams?.videoTitle ?: "",
                        isPlaying = isLivePlaying,
                        positionMs = livePosMs,
                        durationMs = liveDurMs,
                        onTogglePlay = {
                            runCatching { MPVLib.command(arrayOf("cycle", "pause")) }
                        },
                        onDismiss = {
                            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                            val target = activePlayerParams
                            activePlayerParams = null
                            pendingMiniplayerResume = null
                            if (target != null && !target.preserveWatchHistory && !target.videoPath.startsWith("http://") && !target.videoPath.startsWith("https://")) {
                                scope.launch {
                                    mediaStore.setLastPlayed(target.videoPath, target.videoTitle)
                                }
                            }
                            runCatching { MPVLib.command(arrayOf("stop")) }
                            MediaPlaybackService.stop(context)
                        },
                        onExpand = {
                            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                            val cur = activePlayerParams
                            if (cur != null) {
                                activePlayerParams = cur.copy(
                                    startInPortrait = true,
                                    startInYouTubePortrait = true,
                                    expandToken = cur.expandToken + 1
                                )
                            }
                        },
                        isBottomNavVisible = isBottomNavVisible,
                        bottomNavHeightDp = 58.dp,
                        miniThumbnailContent = {
                            val path = curParams?.videoPath
                            if (path != null) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    if (thumbBitmap != null) {
                                        Image(
                                            bitmap = thumbBitmap!!.asImageBitmap(),
                                            contentDescription = curParams.videoTitle,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color(0xFF141414)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            BasicText(
                                                text = "▶",
                                                style = TextStyle(
                                                    color = Color.White.copy(alpha = 0.5f),
                                                    fontSize = 18.sp
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        baseContent = {
                            BrowserScreenV2(
                                folders = folders,
                                initialStartupPrefs = browserStartupPrefs,
                                onOpenSettings = {
                                    previousScreenBeforeSettings = Screen.Browser
                                    currentScreen = Screen.Settings()
                                },
                                onPlayVideo = { title, path, mediaId, dateModifiedMs, isPortrait ->
                                    playVideo(title, path, startInPortrait = isPortrait, startInYouTubePortrait = false, mediaId = mediaId, dateModifiedMs = dateModifiedMs)
                                },
                                onPlayBookmark = { title, path, positionMs, mediaId, dateModifiedMs, isPortrait ->
                                    mediaStore.activePlayQueue = null
                                    val cur = activePlayerParams
                                    if (cur != null && cur.videoPath == path) {
                                        activity?.requestedOrientation = if (isPortrait) {
                                            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                        } else {
                                            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                        }
                                        activePlayerParams = cur.copy(
                                            startPositionMs = positionMs,
                                            startInPortrait = isPortrait,
                                            startInYouTubePortrait = false,
                                            expandToken = cur.expandToken + 1,
                                            preserveWatchHistory = true,
                                            bookmarkSeekToken = System.currentTimeMillis()
                                        )
                                        slidingPlayerState.expand()
                                        currentScreen = Screen.Browser
                                    } else {
                                        playVideo(
                                            title = title,
                                            path = path,
                                            startInPortrait = isPortrait,
                                            startInYouTubePortrait = false,
                                            forcePlay = true,
                                            mediaId = mediaId,
                                            dateModifiedMs = dateModifiedMs,
                                            explicitStartPositionMs = positionMs,
                                            preserveWatchHistory = true
                                        )
                                    }
                                },
                                castController = castController,
                                onReturnToPlayer = {
                                    val path = castController?.currentFilePath
                                    val title = castController?.currentVideoTitle ?: "Casting Media"
                                    if (path != null) {
                                        playVideo(title, path, forcePlay = true)
                                    }
                                },
                                onSettingsUpdated = {
                                    appSettings = it
                                    com.freedom.player.core.network.NetworkPrivacyGate.setPrivacyMode(it.privacyMode)
                                },
                                initialSettings = appSettings,
                                isMiniPlayerVisible = isMiniPlayerVisible,
                                onBottomNavVisibilityChanged = { isBottomNavVisible = it },
                                onPlayYouTubeVideo = { resolved ->
                                    val session = YouTubeSessionStore.registerResolvedVideo(resolved)
                                    registerYouTubeStreamMappings(resolved)
                                    val q = session.activeQuality
                                    if (q != null) {
                                        playVideo(
                                            title = resolved.title,
                                            path = q.videoUrl,
                                            startInPortrait = true,
                                            startInYouTubePortrait = true
                                        )
                                    }
                                }
                            )
                        },
                        playerContent = { _ ->
                            val target = activePlayerParams
                            if (target != null) {
                                fun resolvePathAndTitle(activePath: String?, activeTitle: String): Pair<String, String> {
                                    val resolvedPath = activePath ?: (if (MediaPlaybackService.isServiceRunning) MediaPlaybackService.currentVideoPath ?: target.videoPath else target.videoPath)
                                    val resolvedTitle = if (activeTitle.isNotBlank()) activeTitle else (if (MediaPlaybackService.isServiceRunning && MediaPlaybackService.currentVideoPath != null) MediaPlaybackService.currentVideoTitle else target.videoTitle)
                                    return resolvedPath to resolvedTitle
                                }
                                key(target.sessionId) {
                                    PlayerScreen(
                                        videoTitle = target.videoTitle,
                                        videoPath = target.videoPath,
                                        startPositionMs = target.startPositionMs,
                                        trackSwitchToken = target.trackSwitchToken,
                                        preserveWatchHistory = target.preserveWatchHistory,
                                        bookmarkSeekToken = target.bookmarkSeekToken,
                                        startInPortrait = target.startInPortrait,
                                        startInYouTubePortrait = target.startInYouTubePortrait,
                                        expandToken = target.expandToken,
                                        externalSubtitleUrls = target.externalSubtitleUrls,
                                        initialSubtitleTrack = target.activeSubtitleTrack,
                                        initialSubtitlePath = target.activeSubtitlePath,
                                        initialSettings = appSettings,
                                        startPaused = target.startPaused,
                                        initialResumeWatchState = target.initialResumeWatchState,
                                        onInitialResumeConfirmed = { startPosMs ->
                                            activePlayerParams = activePlayerParams?.copy(
                                                startPositionMs = startPosMs,
                                                initialResumeWatchState = null
                                            )
                                        },
                                        onCancelInitialResume = {
                                            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                            runCatching { MPVLib.command(arrayOf("stop")) }
                                            MediaPlaybackService.stop(context)
                                            slidingPlayerState.dismiss()
                                            castReceiverManager?.endActiveSession()
                                            activePlayerParams = null
                                            currentScreen = Screen.Browser
                                        },
                                        slidingPlayerState = slidingPlayerState,
                                        onVideoChanged = { newTitle, newPath ->
                                            val cur = activePlayerParams
                                            if (cur != null && cur.videoPath != newPath) {
                                                activePlayerParams = cur.copy(
                                                    videoTitle = newTitle,
                                                    videoPath = newPath,
                                                    startPositionMs = 0L,
                                                    startInPortrait = true,
                                                    startInYouTubePortrait = true,
                                                    mediaId = -1L,
                                                    dateModifiedMs = 0L,
                                                    preserveWatchHistory = false,
                                                    bookmarkSeekToken = 0L
                                                )
                                                scope.launch {
                                                    if (isNetworkPath(newPath)) {
                                                        YouTubeSessionStore.getSession(newPath)?.resolved?.let { ytResolved ->
                                                            registerYouTubeStreamMappings(ytResolved)
                                                        }
                                                        networkStorageManager.recordPlaybackStartedForUri(newPath, 0L)
                                                    } else {
                                                        mediaStore.recordPlaybackStart(newPath, newTitle, 0L)
                                                    }
                                                }
                                            }
                                        },
                                        onOrientationChanged = { inPortrait, inYouTubePortrait ->
                                            val cur = activePlayerParams
                                            if (cur != null && (cur.startInPortrait != inPortrait || cur.startInYouTubePortrait != inYouTubePortrait || cur.expandToken != 0)) {
                                                activePlayerParams = cur.copy(
                                                    startInPortrait = inPortrait,
                                                    startInYouTubePortrait = inYouTubePortrait,
                                                    expandToken = 0
                                                )
                                            }
                                        },
                                        onSettingsUpdated = { updated ->
                                            appSettings = updated
                                            com.freedom.player.core.network.NetworkPrivacyGate.setPrivacyMode(updated.privacyMode)
                                        },
                                        castController = castController,
                                        onMinimizeToMiniPlayer = { _, _, _ ->
                                            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                            slidingPlayerState.collapse()
                                        },
                                        onKeepCastingAndBrowse = {
                                            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                            slidingPlayerState.collapse()
                                        },
                                        onBack = { finalPositionMs, finalDurationMs, activePath, activeTitle ->
                                            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                            val shouldReturnResult = isExternalLaunch || callingActivityExists

                                            if (shouldReturnResult) {
                                                val finished = finalDurationMs > 0 && finalPositionMs >= finalDurationMs - 1000L
                                                if (finalDurationMs > 0L) {
                                                    onSetResultAndFinish(
                                                        Activity.RESULT_OK,
                                                        MediaIntentResolver.buildPlaybackResultIntent(finalPositionMs, finalDurationMs, finished)
                                                    )
                                                } else {
                                                    onSetResultAndFinish(Activity.RESULT_CANCELED, null)
                                                }
                                            }

                                            val (path, title) = resolvePathAndTitle(activePath, activeTitle)
                                            if (!target.preserveWatchHistory) {
                                                scope.launch {
                                                    val finished = finalDurationMs > 0 && finalPositionMs >= finalDurationMs - 1000L
                                                    val existing = mediaStore.getWatchState(path)
                                                    val isQuickExit = finalPositionMs < 5_000L && !finished
                                                    val posToSave = if (isQuickExit && existing != null) existing.positionMs else (if (finished) 0L else finalPositionMs)
                                                    val finishedToSave = if (isQuickExit && existing != null) existing.isFinished else finished
                                                    val durationToSave = if (finalDurationMs > 0L) finalDurationMs else (existing?.durationMs ?: 0L)
                                                    if (!isNetworkPath(path)) {
                                                        mediaStore.setWatchState(
                                                            path,
                                                            WatchState(
                                                                positionMs = posToSave,
                                                                durationMs = durationToSave,
                                                                isFinished = finishedToSave,
                                                                lastPlayedAtMs = System.currentTimeMillis(),
                                                                resumePreference = existing?.resumePreference ?: ResumePreference.ALWAYS_ASK
                                                            )
                                                        )
                                                        mediaStore.setLastPlayed(path, title)
                                                    }
                                                    networkStorageManager.recordWatchState(path, posToSave, durationToSave, finishedToSave)
                                                }
                                            }
                                            if (shouldReturnResult) {
                                                onFinish()
                                            } else {
                                                slidingPlayerState.dismiss()
                                                activePlayerParams = null
                                            }
                                        },
                                        onVideoEnded = { finalDurationMs, inPortrait, inYouTubePortrait, activePath, activeTitle ->
                                            val shouldReturnResult = isExternalLaunch || callingActivityExists

                                            if (shouldReturnResult) {
                                                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                                onSetResultAndFinish(
                                                    Activity.RESULT_OK,
                                                    MediaIntentResolver.buildPlaybackResultIntent(finalDurationMs, finalDurationMs, true)
                                                )
                                                onFinish()
                                            } else {
                                                val (path, title) = resolvePathAndTitle(activePath, activeTitle)
                                                playlistNavigator.playNextOrBack(
                                                    finishedTitle = title,
                                                    finishedPath = path,
                                                    finalDurationMs = finalDurationMs,
                                                    inPortrait = inPortrait,
                                                    loopState = MediaPlaybackService.currentLoopState,
                                                    inYouTubePortrait = inYouTubePortrait,
                                                    preserveWatchHistory = target.preserveWatchHistory
                                                )
                                            }
                                        },
                                        onNextVideo = { pos, dur, inPortrait, inYouTubePortrait, activePath, activeTitle ->
                                            val (path, title) = resolvePathAndTitle(activePath, activeTitle)
                                            playlistNavigator.skipToNextVideo(path, title, pos, dur, inPortrait = inPortrait, loopState = MediaPlaybackService.currentLoopState, inYouTubePortrait = inYouTubePortrait)
                                        },
                                        onPreviousVideo = { pos, dur, inPortrait, inYouTubePortrait, activePath, activeTitle ->
                                            val (path, title) = resolvePathAndTitle(activePath, activeTitle)
                                            playlistNavigator.skipToPreviousVideo(path, title, pos, dur, inPortrait = inPortrait, loopState = MediaPlaybackService.currentLoopState, inYouTubePortrait = inYouTubePortrait)
                                        },
                                        onNextFolderVideo = { pos, dur, inPortrait, inYouTubePortrait, activePath, activeTitle ->
                                            val (path, title) = resolvePathAndTitle(activePath, activeTitle)
                                            playlistNavigator.skipToNextFolderVideo(path, title, pos, dur, inPortrait = inPortrait, loopState = MediaPlaybackService.currentLoopState, inYouTubePortrait = inYouTubePortrait)
                                        },
                                        onPreviousFolderVideo = { pos, dur, inPortrait, inYouTubePortrait, activePath, activeTitle ->
                                            val (path, title) = resolvePathAndTitle(activePath, activeTitle)
                                            playlistNavigator.skipToPreviousFolderVideo(path, title, pos, dur, inPortrait = inPortrait, loopState = MediaPlaybackService.currentLoopState, inYouTubePortrait = inYouTubePortrait)
                                        },
                                        onOpenSettings = { posMs, openStudio, sid, subPath, curPath, curTitle, inPortrait, inState2 ->
                                            previousScreenBeforeSettings = Screen.Browser
                                            val cur = activePlayerParams
                                            if (cur != null) {
                                                activePlayerParams = cur.copy(
                                                    videoTitle = curTitle,
                                                    videoPath = curPath ?: cur.videoPath,
                                                    startPositionMs = posMs,
                                                    activeSubtitleTrack = sid ?: cur.activeSubtitleTrack,
                                                    activeSubtitlePath = subPath ?: cur.activeSubtitlePath,
                                                    startInPortrait = inPortrait,
                                                    startInYouTubePortrait = inState2,
                                                    expandToken = 0
                                                )
                                            }
                                            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                                            currentScreen = Screen.Settings(
                                                openLayoutStudio = openStudio,
                                                returnToPlayerOnClose = true
                                            )
                                        },
                                        onPlaybackThumbnailCaptured = if (target.mediaId > 0 && !ThumbnailEngine.hasThumbnail(context, target.mediaId, target.dateModifiedMs)) {
                                            { bmp -> ThumbnailEngine.saveCapturedThumbnail(context, target.mediaId, target.dateModifiedMs, bmp) }
                                        } else null
                                    )
                                }
                            }
                        }
                    )
                }
                is Screen.Resume -> {
                    SmartResumeDialog(
                        title = screen.title,
                        watchState = screen.watchState,
                        onCancel = {
                            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                            currentScreen = Screen.Browser
                        },
                        onStartOver = { useByDefault ->
                            val ytCachedUrl = if (YouTubeUrlParser.isYouTubeUrl(screen.path)) {
                                YouTubeSessionStore.getSession(screen.path)?.activeQuality?.videoUrl
                            } else null
                            val playPath = ytCachedUrl ?: screen.path
                            val usePortrait = screen.inPortrait || screen.inYouTubePortrait || ytCachedUrl != null
                            val useYouTubePortrait = screen.inYouTubePortrait || ytCachedUrl != null
                            activity?.requestedOrientation = if (usePortrait) {
                                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            }
                            if (useByDefault) {
                                appSettings = appSettings.copy(resumePlaybackMode = SmartResume.MODE_START_OVER)
                            }
                            activePlayerParams = ActivePlayerParams(
                                videoTitle = screen.title,
                                videoPath = playPath,
                                startPositionMs = 0L,
                                startInPortrait = usePortrait,
                                startInYouTubePortrait = useYouTubePortrait
                            )
                            slidingPlayerState.expandImmediate()
                            currentScreen = Screen.Browser
                            scope.launch {
                                if (useByDefault) mediaStore.setResumePlaybackMode(SmartResume.MODE_START_OVER)
                                if (isNetworkPath(playPath)) {
                                    networkStorageManager.recordPlaybackStartedForUri(playPath, screen.watchState.durationMs)
                                } else {
                                    mediaStore.recordPlaybackStart(playPath, screen.title, screen.watchState.durationMs)
                                }
                            }
                        },
                        onResume = { useByDefault ->
                            val ytCachedUrl = if (YouTubeUrlParser.isYouTubeUrl(screen.path)) {
                                YouTubeSessionStore.getSession(screen.path)?.activeQuality?.videoUrl
                            } else null
                            val playPath = ytCachedUrl ?: screen.path
                            val usePortrait = screen.inPortrait || screen.inYouTubePortrait || ytCachedUrl != null
                            val useYouTubePortrait = screen.inYouTubePortrait || ytCachedUrl != null
                            activity?.requestedOrientation = if (usePortrait) {
                                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            }
                            if (useByDefault) {
                                appSettings = appSettings.copy(resumePlaybackMode = SmartResume.MODE_RESUME)
                            }
                            activePlayerParams = ActivePlayerParams(
                                videoTitle = screen.title,
                                videoPath = playPath,
                                startPositionMs = screen.watchState.positionMs,
                                startInPortrait = usePortrait,
                                startInYouTubePortrait = useYouTubePortrait
                            )
                            slidingPlayerState.expandImmediate()
                            currentScreen = Screen.Browser
                            scope.launch {
                                if (useByDefault) mediaStore.setResumePlaybackMode(SmartResume.MODE_RESUME)
                                if (isNetworkPath(playPath)) {
                                    networkStorageManager.recordPlaybackStartedForUri(playPath, screen.watchState.durationMs)
                                } else {
                                    mediaStore.recordPlaybackStart(playPath, screen.title, screen.watchState.durationMs)
                                }
                            }
                        }
                    )
                }
                is Screen.Player -> {
                    val path = screen.videoPath
                    if (path != null) {
                        LaunchedEffect(path) {
                            activePlayerParams = ActivePlayerParams(
                                videoTitle = screen.videoTitle,
                                videoPath = path,
                                startPositionMs = screen.startPositionMs,
                                startInPortrait = screen.startInPortrait,
                                startInYouTubePortrait = screen.startInYouTubePortrait,
                                externalSubtitleUrls = screen.externalSubtitleUrls,
                                activeSubtitleTrack = screen.activeSubtitleTrack,
                                activeSubtitlePath = screen.activeSubtitlePath,
                                startPaused = screen.startPaused,
                                mediaId = screen.mediaId,
                                dateModifiedMs = screen.dateModifiedMs
                            )
                            slidingPlayerState.expandImmediate()
                            currentScreen = Screen.Browser
                        }
                    }
                }
                is Screen.Settings -> {
                    SettingsScreen(
                        onBack = { returnFromSettings() },
                        onCloseStudio = if (screen.returnToPlayerOnClose) {
                            { returnFromSettings() }
                        } else null,
                        onSettingsUpdated = {
                            appSettings = it
                            com.freedom.player.core.network.NetworkPrivacyGate.setPrivacyMode(it.privacyMode)
                        },
                        initialOpenStudio = screen.openLayoutStudio,
                        initialSettings = appSettings,
                        onReplayOnboardingTour = {
                            isOnboardingReplay = true
                            showOnboardingTour = true
                        }
                    )
                }
            }

            if (showOnboardingTour) {
                com.freedom.player.core.ui.onboarding.OnboardingTourScreen(
                    appSettings = appSettings,
                    hasMediaPermission = hasPermission,
                    onRequestMediaPermission = {
                        permissionLauncher.launch(StoragePermissionHelper.getRequiredRuntimePermission())
                    },
                    hasNotificationPermission = hasNotificationPermission,
                    onRequestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    isReplay = isOnboardingReplay,
                    onCompleteTour = { selectedTheme, privacyMode, selectedPresetName ->
                        val presetConfig = com.freedom.player.core.data.StudioTemplates.loadFactoryPreset(selectedPresetName, context)
                        val updated = presetConfig.applyTo(appSettings).copy(
                            appTheme = selectedTheme,
                            privacyMode = privacyMode,
                            customStudioLayout = presetConfig,
                            activePresetName = selectedPresetName,
                            isCustomModeActive = true
                        )
                        appSettings = updated
                        com.freedom.player.core.network.NetworkPrivacyGate.setPrivacyMode(updated.privacyMode)
                        scope.launch { mediaStore.saveAppSettings(updated) }
                        mediaStore.setOnboardingCompleted(true)
                        showOnboardingTour = false
                        isOnboardingReplay = false
                    },
                    onSkipTour = {
                        if (!isOnboardingReplay) {
                            val defaultPreset = com.freedom.player.core.data.StudioTemplates.clonePillYouTube(context)
                            val updated = defaultPreset.applyTo(appSettings).copy(
                                appTheme = "dark",
                                privacyMode = true,
                                customStudioLayout = defaultPreset,
                                activePresetName = com.freedom.player.core.data.StudioTemplates.DEFAULT_PRESET_NAME,
                                isCustomModeActive = true
                            )
                            appSettings = updated
                            com.freedom.player.core.network.NetworkPrivacyGate.setPrivacyMode(true)
                            scope.launch { mediaStore.saveAppSettings(updated) }
                            mediaStore.setOnboardingCompleted(true)
                        }
                        showOnboardingTour = false
                        isOnboardingReplay = false
                    }
                )
            }

            if (showSplash) {
                StartupSplashScreen(
                    appIconId = appSettings.appIcon,
                    onAnimationFinished = { showSplash = false }
                )
            }

            pendingRemoteIntent?.let { pending ->
                Dialog(
                    onDismissRequest = { pendingRemoteIntent = null }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .clip(RoundedCornerShape(28.dp))
                            .background(currentColors.surfaceContainerHigh)
                            .border(1.dp, currentColors.outlineVariant, RoundedCornerShape(28.dp))
                            .padding(22.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(currentColors.accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText("🔒", style = TextStyle(fontSize = 20.sp))
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            BasicText(
                                text = "Privacy Mode Active",
                                style = TextStyle(
                                    color = currentColors.text,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            BasicText(
                                text = "An external application requested to stream a remote URL:\n\n${pending.path}\n\nFreedomPlayer is in 100% Offline Privacy Mode. Would you like to temporarily disable Privacy Mode to play this stream?",
                                style = TextStyle(
                                    color = currentColors.textSecondary,
                                    fontSize = 12.5.sp,
                                    textAlign = TextAlign.Center
                                ),
                                maxLines = 6,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .background(currentColors.surfaceContainer)
                                        .clickable { pendingRemoteIntent = null }
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        text = "Cancel",
                                        style = TextStyle(color = currentColors.text, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .clip(CircleShape)
                                        .background(currentColors.accent)
                                        .clickable {
                                            val target = pending
                                            pendingRemoteIntent = null
                                            val updated = appSettings.copy(privacyMode = false)
                                            appSettings = updated
                                            com.freedom.player.core.network.NetworkPrivacyGate.setPrivacyMode(false)
                                            scope.launch(Dispatchers.IO) {
                                                mediaStore.setAppSettings(updated)
                                            }
                                            MpvInitializer.ensureInitialized(context.applicationContext)
                                            if (YouTubeUrlParser.isYouTubeUrl(target.path)) {
                                                playVideo(target.title, target.path, startInPortrait = true, startInYouTubePortrait = true, explicitStartPositionMs = target.startPos)
                                            } else {
                                                currentScreen = Screen.Player(target.title, target.path, target.startPos, target.subs)
                                            }
                                        }
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        text = "Disable & Play",
                                        style = TextStyle(color = contrastTextOn(currentColors.accent), fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Heads-Up Acceptance Banner for incoming FCast stream requests (when not inside pairing hub)
            IncomingCastBanner(
                visible = incomingCastRequest != null && !isHubVisible,
                senderName = incomingCastRequest?.senderName ?: "",
                videoTitle = incomingCastRequest?.videoTitle ?: "",
                onAccept = {
                    val req = incomingCastRequest ?: return@IncomingCastBanner
                    castReceiverManager?.acceptCast(req)
                },
                onDecline = {
                    val req = incomingCastRequest ?: return@IncomingCastBanner
                    castReceiverManager?.declineCast(req)
                }
            )

            val miniResume = pendingMiniplayerResume
            if (miniResume != null) {
                InPlayerResumeCard(
                    title = miniResume.title,
                    watchState = miniResume.watchState,
                    onCancel = { pendingMiniplayerResume = null },
                    onStartOver = { useByDefault ->
                        val target = miniResume
                        pendingMiniplayerResume = null
                        if (useByDefault) {
                            appSettings = appSettings.copy(resumePlaybackMode = SmartResume.MODE_START_OVER)
                        }
                        scope.launch {
                            if (useByDefault) mediaStore.setResumePlaybackMode(SmartResume.MODE_START_OVER)
                            if (isNetworkPath(target.path)) {
                                networkStorageManager.recordPlaybackStartedForUri(target.path, target.watchState.durationMs)
                            } else {
                                mediaStore.recordPlaybackStart(target.path, target.title, target.watchState.durationMs)
                            }
                            val cur = activePlayerParams
                            if (cur != null) {
                                activePlayerParams = cur.copy(
                                    videoTitle = target.title,
                                    videoPath = target.path,
                                    startPositionMs = 0L,
                                    startInPortrait = true,
                                    startInYouTubePortrait = true,
                                    mediaId = target.mediaId,
                                    dateModifiedMs = target.dateModifiedMs,
                                    trackSwitchToken = System.currentTimeMillis(),
                                    initialResumeWatchState = null
                                )
                            } else {
                                activePlayerParams = ActivePlayerParams(
                                    videoTitle = target.title,
                                    videoPath = target.path,
                                    startPositionMs = 0L,
                                    startInPortrait = false,
                                    startInYouTubePortrait = false,
                                    mediaId = target.mediaId,
                                    dateModifiedMs = target.dateModifiedMs
                                )
                            }
                            currentScreen = Screen.Browser
                        }
                    },
                    onResume = { useByDefault ->
                        val target = miniResume
                        pendingMiniplayerResume = null
                        if (useByDefault) {
                            appSettings = appSettings.copy(resumePlaybackMode = SmartResume.MODE_RESUME)
                        }
                        scope.launch {
                            if (useByDefault) mediaStore.setResumePlaybackMode(SmartResume.MODE_RESUME)
                            if (isNetworkPath(target.path)) {
                                networkStorageManager.recordPlaybackStartedForUri(target.path, target.watchState.durationMs)
                            } else {
                                mediaStore.recordPlaybackStart(target.path, target.title, target.watchState.durationMs)
                            }
                            val cur = activePlayerParams
                            if (cur != null) {
                                activePlayerParams = cur.copy(
                                    videoTitle = target.title,
                                    videoPath = target.path,
                                    startPositionMs = target.watchState.positionMs,
                                    startInPortrait = true,
                                    startInYouTubePortrait = true,
                                    mediaId = target.mediaId,
                                    dateModifiedMs = target.dateModifiedMs,
                                    trackSwitchToken = System.currentTimeMillis(),
                                    initialResumeWatchState = null
                                )
                            } else {
                                activePlayerParams = ActivePlayerParams(
                                    videoTitle = target.title,
                                    videoPath = target.path,
                                    startPositionMs = target.watchState.positionMs,
                                    startInPortrait = false,
                                    startInYouTubePortrait = false,
                                    mediaId = target.mediaId,
                                    dateModifiedMs = target.dateModifiedMs
                                )
                            }
                            currentScreen = Screen.Browser
                        }
                    }
                )
            }
        }
        }
    }
}

private data class PendingRemoteIntent(
    val title: String,
    val path: String,
    val startPos: Long,
    val subs: List<String>
)
