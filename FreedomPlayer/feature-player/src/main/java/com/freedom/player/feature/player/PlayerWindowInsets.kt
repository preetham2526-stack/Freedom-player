package com.freedom.player.feature.player

import android.content.Context
import androidx.compose.ui.Alignment

import android.os.Build
import android.view.Surface
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat


@Composable
fun rememberDisplayRotation(): Int {
    val context = LocalContext.current
    val windowManager = remember(context) { context.getSystemService(Context.WINDOW_SERVICE) as? android.view.WindowManager }
    val displayManager = remember(context) { context.getSystemService(Context.DISPLAY_SERVICE) as? android.hardware.display.DisplayManager }
    val view = androidx.compose.ui.platform.LocalView.current

    val getRotation: () -> Int = remember(context, windowManager, displayManager, view) {
        {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                view.display?.rotation ?: context.display?.rotation ?: displayManager?.getDisplay(android.view.Display.DEFAULT_DISPLAY)?.rotation ?: android.view.Surface.ROTATION_0
            } else {
                @Suppress("DEPRECATION")
                windowManager?.defaultDisplay?.rotation ?: android.view.Surface.ROTATION_0
            }
        }
    }
    var rotation by remember { mutableStateOf(getRotation()) }

    DisposableEffect(context, view) {
        val listener = object : android.hardware.display.DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) {}
            override fun onDisplayRemoved(displayId: Int) {}
            override fun onDisplayChanged(displayId: Int) {
                val newRot = displayManager?.getDisplay(displayId)?.rotation ?: getRotation()
                if (rotation != newRot) {
                    rotation = newRot
                }
            }
        }
        displayManager?.registerDisplayListener(listener, android.os.Handler(android.os.Looper.getMainLooper()))

        val layoutListener = android.view.View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            val curRot = getRotation()
            if (rotation != curRot) {
                rotation = curRot
            }
        }
        view.addOnLayoutChangeListener(layoutListener)

        onDispose {
            displayManager?.unregisterDisplayListener(listener)
            view.removeOnLayoutChangeListener(layoutListener)
        }
    }
    return rotation
}

data class LandscapeEdgeClearance(
    val startPx: Int,
    val endPx: Int,
    val hasNavOnStart: Boolean,
    val hasNavOnEnd: Boolean,
    val hasCutoutOnStart: Boolean,
    val hasCutoutOnEnd: Boolean,
    val hasNavOnLeft: Boolean,
    val hasNavOnRight: Boolean
)

/**
 * Deterministically computes landscape left/right edge insets (navigation bar and display cutout)
 * mapped directly to the reactive display rotation, completely eliminating stale cached insets on 180° flips.
 */
@Composable
fun rememberLandscapeEdgeClearance(includeNavBar: Boolean = true): LandscapeEdgeClearance {
    val rotation = rememberDisplayRotation()
    val view = androidx.compose.ui.platform.LocalView.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val isDeviceLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE

    // Reactively observe insets dispatch on the view hierarchy
    var insetsCompat by remember { mutableStateOf(androidx.core.view.ViewCompat.getRootWindowInsets(view)) }
    DisposableEffect(view) {
        val listener = android.view.View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            val cur = androidx.core.view.ViewCompat.getRootWindowInsets(view)
            if (cur != null) {
                insetsCompat = cur
            }
        }
        view.addOnLayoutChangeListener(listener)
        onDispose {
            view.removeOnLayoutChangeListener(listener)
        }
    }

    // Live reactive Compose insets (Ground Truth from Compose WindowInsetsHolder)
    val cutoutPadding = WindowInsets.displayCutout.asPaddingValues()
    val liveCutoutLeftPx = with(density) { cutoutPadding.calculateLeftPadding(androidx.compose.ui.unit.LayoutDirection.Ltr).roundToPx() }
    val liveCutoutRightPx = with(density) { cutoutPadding.calculateRightPadding(androidx.compose.ui.unit.LayoutDirection.Ltr).roundToPx() }

    val navInsets = insetsCompat?.getInsetsIgnoringVisibility(androidx.core.view.WindowInsetsCompat.Type.navigationBars())
    val cutoutInsets = insetsCompat?.getInsetsIgnoringVisibility(androidx.core.view.WindowInsetsCompat.Type.displayCutout())
    val displayCutout = insetsCompat?.displayCutout

    val composeNavPadding = WindowInsets.navigationBars.asPaddingValues()
    val composeNavLeftPx = with(density) { composeNavPadding.calculateLeftPadding(androidx.compose.ui.unit.LayoutDirection.Ltr).roundToPx() }
    val composeNavRightPx = with(density) { composeNavPadding.calculateRightPadding(androidx.compose.ui.unit.LayoutDirection.Ltr).roundToPx() }

    val rawNavLeftPx = maxOf(navInsets?.left ?: 0, composeNavLeftPx)
    val rawNavRightPx = maxOf(navInsets?.right ?: 0, composeNavRightPx)
    val detectedNavPx = maxOf(rawNavLeftPx, rawNavRightPx)

    // Latch side navigation bar thickness so it never collapses to 0 during transient auto-hide
    var latchedSideNavPx by remember { mutableStateOf(0) }
    if (detectedNavPx > with(density) { 20.dp.roundToPx() }) {
        latchedSideNavPx = detectedNavPx
    }

    // Check if the device has a side navigation bar (3 buttons on side) vs gesture navigation at bottom.
    // A bottom gesture pill is <= 32dp. A stale portrait bottom navbar is ~48dp (144px).
    // In landscape, bottom navbar insets > 32dp are portrait remnants and MUST NOT be mistaken for gesture nav!
    val bottomNavPx = navInsets?.bottom ?: 0
    val maxGestureHeightPx = with(density) { 32.dp.roundToPx() }
    val isBottomGestureNav = isDeviceLandscape && (bottomNavPx in 1..maxGestureHeightPx || (rawNavLeftPx == 0 && rawNavRightPx == 0))

    val rawSideNavPx = if (isBottomGestureNav && latchedSideNavPx == 0) 0 else if (!isBottomGestureNav && latchedSideNavPx > 0) latchedSideNavPx else detectedNavPx
    val sideNavBarPx = if (includeNavBar) rawSideNavPx else 0

    val cutoutLeftPx = maxOf(
        liveCutoutLeftPx,
        displayCutout?.safeInsetLeft ?: 0,
        cutoutInsets?.left ?: 0
    )
    val cutoutRightPx = maxOf(
        liveCutoutRightPx,
        displayCutout?.safeInsetRight ?: 0,
        cutoutInsets?.right ?: 0
    )
    val detectedCutoutPx = maxOf(cutoutLeftPx, cutoutRightPx)
    var latchedCutoutPx by remember { mutableStateOf(0) }
    if (detectedCutoutPx > 0) {
        latchedCutoutPx = detectedCutoutPx
    }

    // Physical Smartphone Geometry & Ground Truth:
    // - ROTATION_90: Phone turned 90° counter-clockwise.
    //   Top of phone (Camera) is on the LEFT. Bottom of phone (3-Button Navbar) is on the RIGHT.
    //   -> Navbar is on the RIGHT (isNavbarOnLeft = false).
    // - ROTATION_270: Phone turned 90° clockwise (Reverse Landscape).
    //   Top of phone (Camera) is on the RIGHT. Bottom of phone (3-Button Navbar) is on the LEFT.
    //   -> Navbar is on the LEFT (isNavbarOnLeft = true).
    val isNavbarOnLeft = when (rotation) {
        android.view.Surface.ROTATION_270 -> true
        android.view.Surface.ROTATION_90 -> false
        else -> when {
            rawNavLeftPx > 0 && rawNavRightPx == 0 -> true
            rawNavRightPx > 0 && rawNavLeftPx == 0 -> false
            cutoutRightPx > 0 -> true
            cutoutLeftPx > 0 -> false
            else -> false
        }
    }

    val hasCutout = latchedCutoutPx > 0
    val hasSideNav = sideNavBarPx > 0

    val physicalLeftPx = if (isNavbarOnLeft) sideNavBarPx else latchedCutoutPx
    val physicalRightPx = if (isNavbarOnLeft) latchedCutoutPx else sideNavBarPx

    val isRtl = layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl
    val startPx = if (isRtl) physicalRightPx else physicalLeftPx
    val endPx = if (isRtl) physicalLeftPx else physicalRightPx

    val hasNavOnLeft = isNavbarOnLeft && hasSideNav
    val hasNavOnRight = !isNavbarOnLeft && hasSideNav
    val hasCutoutOnLeft = !isNavbarOnLeft && hasCutout
    val hasCutoutOnRight = isNavbarOnLeft && hasCutout

    val hasNavOnStart = if (isRtl) hasNavOnRight else hasNavOnLeft
    val hasNavOnEnd = if (isRtl) hasNavOnLeft else hasNavOnRight
    val hasCutoutOnStart = if (isRtl) hasCutoutOnRight else hasCutoutOnLeft
    val hasCutoutOnEnd = if (isRtl) hasCutoutOnLeft else hasCutoutOnRight

    return LandscapeEdgeClearance(
        startPx = startPx,
        endPx = endPx,
        hasNavOnStart = hasNavOnStart,
        hasNavOnEnd = hasNavOnEnd,
        hasCutoutOnStart = hasCutoutOnStart,
        hasCutoutOnEnd = hasCutoutOnEnd,
        hasNavOnLeft = hasNavOnLeft,
        hasNavOnRight = hasNavOnRight
    )
}

@Composable
fun rememberLatchedSystemBarsPadding(): PaddingValues {
    val layoutDirection = LocalLayoutDirection.current
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val rotation = rememberDisplayRotation()
    val current = WindowInsets.systemBars.asPaddingValues()
    val cutout = WindowInsets.displayCutout.asPaddingValues()
    var top by remember(configuration.orientation, rotation) { mutableStateOf(0.dp) }
    var bottom by remember(configuration.orientation, rotation) { mutableStateOf(0.dp) }
    var start by remember(configuration.orientation, rotation) { mutableStateOf(0.dp) }
    var end by remember(configuration.orientation, rotation) { mutableStateOf(0.dp) }
    current.calculateTopPadding().let { if (it > top) top = it }
    current.calculateBottomPadding().let { if (it > bottom) bottom = it }
    current.calculateStartPadding(layoutDirection).let { if (it > start) start = it }
    current.calculateEndPadding(layoutDirection).let { if (it > end) end = it }
    cutout.calculateTopPadding().let { if (it > top) top = it }
    cutout.calculateBottomPadding().let { if (it > bottom) bottom = it }
    cutout.calculateStartPadding(layoutDirection).let { if (it > start) start = it }
    cutout.calculateEndPadding(layoutDirection).let { if (it > end) end = it }
    return PaddingValues(start = start, top = top, end = end, bottom = bottom)
}

/**
 * Shared pill styling for all transient on-screen text overlays (seek offsets,
 * brightness readouts, speed/reverse indicators) — a soft dark rounded background with
 * padding, matching YouTube's OSD style, instead of bare white text directly on the
 * video that can be hard to read against light/busy frames.
 */
@Composable
fun OsdPill(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .background(Color.Black.copy(alpha = 0.70f), RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}
