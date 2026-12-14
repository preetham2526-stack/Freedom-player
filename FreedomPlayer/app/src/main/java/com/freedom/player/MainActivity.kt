package com.freedom.player

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.util.Log
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import com.freedom.player.core.data.MediaLibraryStore
import com.freedom.player.core.playback.MpvInitializer
import com.freedom.player.feature.browser.MediaStoreRepository
import com.freedom.player.feature.player.MediaPlaybackService
import com.freedom.player.feature.networkstorage.NetworkStorageManager
import `is`.xyz.mpv.MPVLib
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import java.io.File

/**
 * Main application activity for FreedomPlayer.
 *
 * Responsibilities:
 * - Window configuration (edge-to-edge system insets).
 * - Global uncaught crash logging.
 * - Initial video intent resolution and external playback routing.
 * - MPV core engine lifecycle initialization and teardown.
 * - Delegating Compose UI layout and screen state to [MainAppHost].
 */
class MainActivity : ComponentActivity() {

    private val mediaRepo by lazy { MediaStoreRepository(this) }
    private val mediaStore by lazy { MediaLibraryStore(this) }
    private val externalIntentState = mutableStateOf<Intent?>(null)

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        externalIntentState.value = intent
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_FreedomPlayer)
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splashScreenView ->
                splashScreenView.remove()
            }
        }

        // True edge-to-edge: content spans the full window at a constant size,
        // and system bars become a translucent overlay drawn on top.
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        // Diagnostic crash handler to capture unhandled thread exceptions
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            Log.e("FreedomPlayer", "CRASH in thread ${thread.name}: ${throwable.message}", throwable)
            try {
                val crashFile = File(filesDir, "crash_log.txt")
                crashFile.writeText("CRASH in thread ${thread.name}: ${throwable.message}\n${throwable.stackTraceToString()}")
            } catch (e: Exception) {
                Log.w("FreedomPlayer", "Failed to write crash log file", e)
            }
            defaultHandler?.uncaughtException(thread, throwable)
        }

        // Cold start: clear persisted browser folder and network browsing state off the main thread so the app always opens to the root folder list.
        mediaStore.setActiveBrowserFolder(null)
        mediaStore.setActiveBrowserTab(0)
        lifecycleScope.launch(Dispatchers.IO) {
            NetworkStorageManager.clearActiveBrowsingState(applicationContext)
        }

        // Handle incoming "Open With" or "Share" intent (Jellyfin, file managers, browsers, YouTube)
        val sharedYtUrl = MediaIntentResolver.extractShareUrl(intent)
        val isViewIntent = intent?.action == Intent.ACTION_VIEW && intent.data != null
        val isExternalFromIntent = isViewIntent || sharedYtUrl != null
        val resolvedPath = when {
            sharedYtUrl != null -> sharedYtUrl
            isViewIntent -> MediaIntentResolver.resolveMediaUri(this, intent!!.data!!)
            else -> null
        }
        val isYouTubeLaunch = com.freedom.player.core.network.youtube.YouTubeUrlParser.isYouTubeUrl(resolvedPath)
        val isRemoteUri = com.freedom.player.core.network.NetworkPrivacyGate.isRemoteUri(resolvedPath)
        val shouldBlockForPrivacy = if (isExternalFromIntent && isRemoteUri) {
            val initialSettings = mediaStore.getInitialAppSettings()
            val isPrivacyActive = initialSettings.privacyMode
            com.freedom.player.core.network.NetworkPrivacyGate.setPrivacyMode(isPrivacyActive)
            isPrivacyActive
        } else {
            false
        }

        val startupSnapshotDeferred: Deferred<StartupSnapshot>? = if (!isExternalFromIntent) {
            // Pre-warm settings, cached folders, and browser startup prefs off the main thread in parallel with setContent
            lifecycleScope.async(Dispatchers.IO) {
                val initial = mediaStore.getInitialAppSettings()
                com.freedom.player.core.network.NetworkPrivacyGate.setPrivacyMode(initial.privacyMode)
                val fastFolders = mediaRepo.getFastFolders()
                val browserPrefs = mediaStore.getBrowserStartupPrefsSync()
                StartupSnapshot(
                    appSettings = initial,
                    folders = fastFolders,
                    browserPrefs = browserPrefs
                )
            }
        } else {
            null
        }

        val initialScreen: Screen = if (isExternalFromIntent && !shouldBlockForPrivacy && !isYouTubeLaunch) {
            val title = MediaIntentResolver.extractVideoTitle(this, intent)
            val startPos = MediaIntentResolver.extractStartPosition(intent)
            val subs = MediaIntentResolver.extractSubtitleUrls(intent)
            Screen.Player(title, resolvedPath, startPos, subs)
        } else {
            Screen.Browser
        }

        if (isExternalFromIntent && (shouldBlockForPrivacy || isYouTubeLaunch)) {
            externalIntentState.value = intent
        }

        // Initialize MPV Engine (synchronous for direct video launches; deferred past initial UI render on normal launch)
        if (isExternalFromIntent && !shouldBlockForPrivacy) {
            MpvInitializer.ensureInitialized(applicationContext)
        } else {
            Looper.myQueue().addIdleHandler {
                lifecycleScope.launch(Dispatchers.IO) {
                    kotlinx.coroutines.delay(3000)
                    MpvInitializer.ensureInitialized(applicationContext)
                }
                false
            }
        }

        val callerExpectsResult = callingActivity != null

        setContent {
            MainAppHost(
                initialScreen = initialScreen,
                isExternalFromIntent = isExternalFromIntent,
                externalIntentState = externalIntentState,
                onClearExternalIntent = { externalIntentState.value = null },
                mediaRepo = mediaRepo,
                mediaStore = mediaStore,
                startupSnapshotDeferred = startupSnapshotDeferred,
                onSetResultAndFinish = { resultCode, resultData ->
                    if (resultData != null) {
                        setResult(resultCode, resultData)
                    } else {
                        setResult(resultCode)
                    }
                },
                onFinish = { finish() },
                callingActivityExists = callerExpectsResult
            )
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: android.content.res.Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        if (!isInPictureInPictureMode) {
            // If exiting PiP and not in the foreground (e.g. user dismissed PiP window with 'X'), pause
            if (!lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                try {
                    MPVLib.command(arrayOf("set", "pause", "yes"))
                } catch (e: Exception) {
                    Log.w("MainActivity", "Failed to pause playback on PiP exit", e)
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            MediaPlaybackService.stop(this)
        } catch (e: Exception) {
            Log.w("MainActivity", "Failed to stop MediaPlaybackService", e)
        }
        try {
            MpvInitializer.destroy()
        } catch (e: Exception) {
            Log.e("MainActivity", "Failed to destroy MPVLib via MpvInitializer", e)
        }
    }
}
