package com.freedom.player.core.ui.settings

import android.content.Context
import android.graphics.Rect
import android.os.Build
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

enum class StudioNavMode {
    THREE_BUTTON,   // 3-button navbar (on the physical right edge in landscape)
    GESTURE,        // Full gestural navigation (thin gesture bar at bottom)
    NONE            // Completely hidden / immersive fullscreen
}

/**
 * Universal display geometry model capturing the true physical hardware canvas
 * and live system insets of the host device regardless of the current orientation.
 */
data class StudioDeviceGeometry(
    val physicalWidthDp: Float,
    val physicalHeightDp: Float,
    val physicalAspectRatio: Float,
    val cutoutMarginDp: Float,
    val navBarMarginDp: Float,
    val isBottomGestureNav: Boolean,
    val hasCutout: Boolean,
    val hasSideNav: Boolean,
    val navMode: StudioNavMode = StudioNavMode.THREE_BUTTON
)

@Composable
internal fun rememberStudioDeviceGeometry(): StudioDeviceGeometry {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current.density
    val configuration = LocalConfiguration.current

    return remember(context, view, density, configuration) {
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        
        // 1. Calculate true physical hardware display pixel bounds
        val bounds = Rect()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && windowManager != null) {
            val metrics = windowManager.maximumWindowMetrics
            bounds.set(metrics.bounds)
        } else if (windowManager != null) {
            @Suppress("DEPRECATION")
            val dm = DisplayMetrics()
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getRealMetrics(dm)
            bounds.set(0, 0, dm.widthPixels, dm.heightPixels)
        }

        val pxWidth = maxOf(bounds.width(), bounds.height()).toFloat()
        val pxHeight = minOf(bounds.width(), bounds.height()).toFloat()

        // Fallback to configuration if window metrics returned 0 (e.g. edge cases)
        val (finalWidthDp, finalHeightDp) = if (pxWidth > 0f && pxHeight > 0f && density > 0f) {
            (pxWidth / density) to (pxHeight / density)
        } else {
            val maxCfg = maxOf(configuration.screenWidthDp, configuration.screenHeightDp).toFloat()
            val minCfg = minOf(configuration.screenWidthDp, configuration.screenHeightDp).toFloat()
            maxCfg to minCfg
        }

        val aspectRatio = if (finalHeightDp > 0f) {
            (finalWidthDp / finalHeightDp).coerceIn(1.33f, 2.6f)
        } else {
            16f / 9f
        }

        // 2. Query live physical insets (cutout / hole punch & navigation bars)
        val insetsCompat = ViewCompat.getRootWindowInsets(view)
        val cutoutInsets = insetsCompat?.getInsetsIgnoringVisibility(WindowInsetsCompat.Type.displayCutout())
        val navInsets = insetsCompat?.getInsetsIgnoringVisibility(WindowInsetsCompat.Type.navigationBars())

        // In landscape, camera cutout is on the side (thickness corresponds to portrait top cutout)
        val rawCutoutPx = maxOf(
            cutoutInsets?.left ?: 0,
            cutoutInsets?.right ?: 0,
            cutoutInsets?.top ?: 0
        )
        val cutoutDp = if (density > 0f) (rawCutoutPx / density) else 0f

        // System navigation mode detection:
        // 0 = 3-button navigation, 1 = 2-button navigation, 2 = full gesture navigation
        val navModeSetting = try {
            android.provider.Settings.Secure.getInt(context.contentResolver, "navigation_mode", 0)
        } catch (_: Exception) {
            0
        }

        val hasSideInsets = (navInsets?.left ?: 0) > 0 || (navInsets?.right ?: 0) > 0
        val isBottomGesture = (navInsets?.bottom ?: 0) > 0 && !hasSideInsets

        val navMode = when {
            navModeSetting == 2 || isBottomGesture -> StudioNavMode.GESTURE
            navModeSetting == 0 || hasSideInsets -> StudioNavMode.THREE_BUTTON
            else -> if (hasSideInsets) StudioNavMode.THREE_BUTTON else StudioNavMode.GESTURE
        }

        val rawNavPx = when (navMode) {
            StudioNavMode.THREE_BUTTON -> {
                val detected = maxOf(navInsets?.left ?: 0, navInsets?.right ?: 0)
                if (detected > 0) detected else (48f * density).toInt()
            }
            StudioNavMode.GESTURE -> 0
            StudioNavMode.NONE -> 0
        }
        val navBarDp = if (density > 0f) (rawNavPx / density) else 0f

        StudioDeviceGeometry(
            physicalWidthDp = finalWidthDp,
            physicalHeightDp = finalHeightDp,
            physicalAspectRatio = aspectRatio,
            cutoutMarginDp = cutoutDp,
            navBarMarginDp = navBarDp,
            isBottomGestureNav = isBottomGesture,
            hasCutout = cutoutDp > 0f,
            hasSideNav = navBarDp > 0f && navMode == StudioNavMode.THREE_BUTTON,
            navMode = navMode
        )
    }
}
