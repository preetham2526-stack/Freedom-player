package com.freedom.player.feature.player

import android.app.Activity
import androidx.compose.runtime.*
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

@Composable
fun PlayerSystemBarsEffect(
    playerState: PlayerState,
    activity: Activity?
) {
    DisposableEffect(activity) {
        val window = activity?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = false
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            // Restore status bar to transparent; MainAppHost owns navigationBarColor outside expanded player
            window?.statusBarColor = android.graphics.Color.TRANSPARENT
        }
    }
    // Independent control of Status Bar and Navigation Bar in landscape player.
    // Portrait always shows both with solid black background, and Screen Lock hides both.
    LaunchedEffect(
        playerState.controlsVisible,
        playerState.orientationMode,
        playerState.isLocked,
        playerState.showStatusBarInPlayer,
        playerState.showNavBarInPlayer,
        playerState.transparentStatusBarInLandscape,
        playerState.transparentNavBarInLandscape,
        activity
    ) {
        val window = activity?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        val isPortrait = playerState.orientationMode == PlayerOrientationMode.PORTRAIT
        val controlsActive = playerState.controlsVisible && !playerState.isLocked

        val showStatus = isPortrait || (controlsActive && playerState.showStatusBarInPlayer)
        val showNav = isPortrait || (controlsActive && playerState.showNavBarInPlayer)

        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false

        if (isPortrait) {
            window.statusBarColor = android.graphics.Color.BLACK
            window.navigationBarColor = android.graphics.Color.BLACK
        } else {
            // Landscape mode: Respect user setting for transparent vs solid black status & navigation bar
            window.statusBarColor = if (playerState.transparentStatusBarInLandscape) android.graphics.Color.TRANSPARENT else android.graphics.Color.BLACK
            window.navigationBarColor = if (playerState.transparentNavBarInLandscape) android.graphics.Color.TRANSPARENT else android.graphics.Color.BLACK
        }

        if (showStatus) {
            controller.show(WindowInsetsCompat.Type.statusBars())
        } else {
            controller.hide(WindowInsetsCompat.Type.statusBars())
        }

        if (showNav) {
            controller.show(WindowInsetsCompat.Type.navigationBars())
        } else {
            controller.hide(WindowInsetsCompat.Type.navigationBars())
        }
    }

}
