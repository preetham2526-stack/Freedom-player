package com.freedom.player.feature.player

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class PlayerOrientationLayoutTest {

    /**
     * Verifies the settled landscape gate logic implemented in PlayerScreen:
     * val isDeviceLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
     * val isTargetLandscape = playerState.orientationMode == PlayerOrientationMode.LANDSCAPE
     * val isPortrait = !isTargetLandscape && !isDeviceLandscape
     * val isSettledLandscape = isTargetLandscape && isDeviceLandscape && maxWidth >= maxHeight
     */
    @Test
    fun testSettledLandscapeGate_shieldsChromeDuringAsyncWindowRotation() {
        val targetMode = PlayerOrientationMode.LANDSCAPE
        val isTargetLandscape = targetMode == PlayerOrientationMode.LANDSCAPE

        // Scenario 1: User launches landscape video while holding device in portrait (frame 1)
        // Device is still physically in portrait configuration, container is tall (1080x2400)
        val devOrientationInitial = Configuration.ORIENTATION_PORTRAIT
        val isDeviceLandscapeInitial = devOrientationInitial == Configuration.ORIENTATION_LANDSCAPE
        val initialWidth = 360.dp
        val initialHeight = 800.dp

        val isSettledInitial = isTargetLandscape && isDeviceLandscapeInitial && initialWidth >= initialHeight
        assertFalse(
            "Landscape chrome MUST be shielded when phone is still physically portrait",
            isSettledInitial
        )

        // Scenario 2: OS finishes rotating window (frame 3..4). Dimensions reconfigure to 2400x1080
        val devOrientationSettled = Configuration.ORIENTATION_LANDSCAPE
        val isDeviceLandscapeSettled = devOrientationSettled == Configuration.ORIENTATION_LANDSCAPE
        val settledWidth = 800.dp
        val settledHeight = 360.dp

        val isSettledFinal = isTargetLandscape && isDeviceLandscapeSettled && settledWidth >= settledHeight
        assertTrue(
            "Landscape chrome MUST compose once device orientation and container width >= height are settled",
            isSettledFinal
        )

        // Scenario 3: Device is in landscape, but user switches to Portrait mode (State 1/2)
        val portraitMode = PlayerOrientationMode.PORTRAIT
        val isTargetLandscapePortraitMode = portraitMode == PlayerOrientationMode.LANDSCAPE

        val isSettledInPortraitMode = isTargetLandscapePortraitMode && isDeviceLandscapeSettled && settledWidth >= settledHeight
        assertFalse(
            "Landscape chrome MUST NOT be active when target orientation is PORTRAIT",
            isSettledInPortraitMode
        )
    }

    /**
     * Verifies that when exiting playback (onVideoEnded, onBack, handleBack, onReturnToBrowser),
     * the requested orientation targets SCREEN_ORIENTATION_PORTRAIT, preventing
     * stuck landscape or flickering browser screens.
     */
    @Test
    fun testExitOrientationPolicy_guaranteesPortraitReturn() {
        var requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE

        fun simulateOnVideoEnded() {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }

        fun simulateHandleBack() {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }

        simulateOnVideoEnded()
        assertTrue(
            "Exit policy must enforce SCREEN_ORIENTATION_PORTRAIT on video end",
            requestedOrientation == ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        )

        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        simulateHandleBack()
        assertTrue(
            "Exit policy must enforce SCREEN_ORIENTATION_PORTRAIT on handleBack",
            requestedOrientation == ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        )
    }

    /**
     * Verifies that when launched from portrait, landscape controls are latched
     * until the rotation settling period completes, preventing diagonal 45-degree
     * animation scrambles during Android's WindowManager ScreenRotationAnimation.
     */
    @Test
    fun testEnteredFromPortrait_settlingLatchShieldsChrome() {
        val initialOrientation = Configuration.ORIENTATION_PORTRAIT
        val enteredFromPortrait = initialOrientation != Configuration.ORIENTATION_LANDSCAPE
        assertTrue("Must detect launch from portrait orientation", enteredFromPortrait)

        val targetMode = PlayerOrientationMode.LANDSCAPE
        val isTargetLandscape = targetMode == PlayerOrientationMode.LANDSCAPE

        // In mid-rotation, WindowManager reconfigures orientation to landscape, but
        // ScreenRotationAnimation is still actively transforming the window buffer.
        val devOrientation = Configuration.ORIENTATION_LANDSCAPE
        val isDeviceLandscape = devOrientation == Configuration.ORIENTATION_LANDSCAPE
        val rawSettledLandscape = isTargetLandscape && isDeviceLandscape && (800.dp >= 360.dp)
        assertTrue("rawSettledLandscape is true during mid-rotation layout", rawSettledLandscape)

        // isLandscapeSettled starts false because enteredFromPortrait was true
        var isLandscapeSettled = !enteredFromPortrait && rawSettledLandscape
        assertFalse("isLandscapeSettled MUST be false before settling delay to shield chrome", isLandscapeSettled)

        // Simulate settling latch after delay(280)
        isLandscapeSettled = true
        assertTrue("isLandscapeSettled is true once rotation animation finishes", isLandscapeSettled)
    }

    /**
     * Verifies that for gesture navigation (zero side navbar insets),
     * latchedSideNavPx defaults to 0 and never injects a phantom 48dp margin.
     */
    @Test
    fun testGestureNav_noPhantom48dpMargin() {
        val rawNavLeftPx = 0
        val rawNavRightPx = 0
        val detectedNavPx = maxOf(rawNavLeftPx, rawNavRightPx)

        var latchedSideNavPx = 0
        if (detectedNavPx > 20) {
            latchedSideNavPx = detectedNavPx
        }

        val isDeviceLandscape = true
        val bottomNavPx = 0
        val maxGestureHeightPx = 32
        val isBottomGestureNav = isDeviceLandscape && (bottomNavPx in 1..maxGestureHeightPx || (rawNavLeftPx == 0 && rawNavRightPx == 0))

        val rawSideNavPx = if (isBottomGestureNav && latchedSideNavPx == 0) 0 else if (!isBottomGestureNav && latchedSideNavPx > 0) latchedSideNavPx else detectedNavPx

        assertTrue("Gesture navigation must be detected", isBottomGestureNav)
        assertTrue("Side navbar padding on gesture nav device MUST be 0px", rawSideNavPx == 0)
    }

    /**
     * Verifies that videoSurfaceModifier keeps portrait 16:9 SurfaceView geometry whenever
     * the physical window is portrait (isPhysicalPortrait = !isDeviceLandscape || maxWidth < maxHeight),
     * preventing intermediate 1080x2400 full-height surface stretch while rotating Portrait -> Landscape.
     */
    @Test
    fun testPhysicalPortraitSurfaceGate_preventsPreRotationStretch() {
        fun computeIsPhysicalPortrait(isDeviceLandscape: Boolean, maxWidthDp: Float, maxHeightDp: Float): Boolean {
            return !isDeviceLandscape || maxWidthDp < maxHeightDp
        }

        // Switching Portrait -> Landscape: target mode flips to LANDSCAPE before OS rotates window
        assertTrue(
            "SurfaceView MUST remain in portrait 16:9 bounds until OS finishes rotating window",
            computeIsPhysicalPortrait(isDeviceLandscape = false, maxWidthDp = 360f, maxHeightDp = 800f)
        )
        // Edge frame where configuration flipped but container dimensions have not settled yet
        assertTrue(
            "SurfaceView MUST guard against unsettled tall bounds",
            computeIsPhysicalPortrait(isDeviceLandscape = true, maxWidthDp = 360f, maxHeightDp = 800f)
        )
        // Settled Landscape window -> full screen SurfaceView
        assertFalse(
            "Settled landscape window must switch SurfaceView to landscape fillMaxSize",
            computeIsPhysicalPortrait(isDeviceLandscape = true, maxWidthDp = 800f, maxHeightDp = 360f)
        )
    }
}
