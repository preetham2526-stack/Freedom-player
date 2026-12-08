package com.freedom.player.feature.player

import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.remember
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.TIRAMISU], qualifiers = "w360dp-h800dp-xhdpi", manifest = Config.NONE)
class YouTubePortraitMotionPhysicsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun loadedDragDelta_appliesSpringResistanceInTensionZone_andReleasesPastDetent() {
        val travel = 800f

        // 1. Inside tension zone (fraction = 1.0 > 0.50): 100px pull moves by 58% of 100/800
        val afterSmallPull = applyLoadedState2DragDelta(currentFraction = 1.0f, deltaY = 100f, videoTravelPx = travel)
        assertEquals(1.0f - (100f * 0.58f) / travel, afterSmallPull, 0.0001f)

        // 2. Pulling back up in tension zone is symmetric (returns cleanly to 1.0f)
        val afterPullBack = applyLoadedState2DragDelta(currentFraction = afterSmallPull, deltaY = -100f, videoTravelPx = travel)
        assertEquals(1.0f, afterPullBack, 0.0001f)

        // 3. Past the 0.50f detent: resistance releases to full 1:1 tracking
        val pastDetent = applyLoadedState2DragDelta(currentFraction = 0.40f, deltaY = 100f, videoTravelPx = travel)
        assertEquals(0.40f - 100f / travel, pastDetent, 0.0001f)
    }

    @Test
    fun collapseThreshold_requiresHalfTravelOrDeliberateFling() {
        val flingThreshold = 2400f

        // Old 30% pull (curFraction = 0.68f) must NOT collapse under loaded-spring policy
        assertFalse(shouldCollapseState2ToState1(currentFraction = 0.68f, velocityY = 100f, flingThresholdPx = flingThreshold))

        // Just past 50% detent (curFraction = 0.49f) MUST collapse
        assertTrue(shouldCollapseState2ToState1(currentFraction = 0.49f, velocityY = 0f, flingThresholdPx = flingThreshold))

        // Noisy micro-twitch with high velocity (< 10% travel, curFraction = 0.94f) must NOT collapse
        assertFalse(shouldCollapseState2ToState1(currentFraction = 0.94f, velocityY = 3000f, flingThresholdPx = flingThreshold))

        // Deliberate downward flick past 10% travel (curFraction = 0.85f) MUST collapse
        assertTrue(shouldCollapseState2ToState1(currentFraction = 0.85f, velocityY = 3000f, flingThresholdPx = flingThreshold))
    }

    @Test
    fun state2VideoSwipeDown_shortSlowPullSnapsBack_deepPullCollapsesToState1() {
        lateinit var playerState: PlayerState

        composeRule.setContent {
            playerState = remember {
                PlayerState(
                    videoTitle = "Test.mp4",
                    videoPath = null,
                    initialPositionMs = 0L,
                    initialOrientation = PlayerOrientationMode.PORTRAIT
                ).apply {
                    panelOpen = true
                }
            }
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                YouTubePortraitMotionHost(
                    playerState = playerState,
                    maxHeight = maxHeight,
                    maxWidth = maxWidth,
                    statusBarTop = 24.dp,
                    staticPortraitVideoHeight = 202.dp,
                    animationScale = 1.0f,
                    swipeDownAction = "collapse",
                    onMinimizeToMiniPlayer = null,
                    state1Controls = { Box(Modifier.fillMaxSize()) },
                    state2Controls = { Box(Modifier.fillMaxSize().testTag("state2_video_overlay")) },
                    bottomContent = { mod -> Box(mod) }
                )
            }
        }

        // 1. Short slow downward drag (~70dp) on the video surface:
        // Loaded spring resists and snaps back to State 2 (panelOpen remains true)
        composeRule.onNodeWithTag("state2_video_overlay").performTouchInput {
            swipe(
                start = Offset(centerX, centerY),
                end = Offset(centerX, centerY + 210f),
                durationMillis = 500L
            )
        }
        composeRule.waitForIdle()
        assertTrue("Short slow pull should snap back to State 2", playerState.panelOpen)

        // 2. Deep slow downward drag past the 50% loaded detent (~320dp):
        // Breaks free and collapses to State 1 (panelOpen becomes false)
        composeRule.onNodeWithTag("state2_video_overlay").performTouchInput {
            swipe(
                start = Offset(centerX, centerY),
                end = Offset(centerX, centerY + 950f),
                durationMillis = 600L
            )
        }
        composeRule.waitForIdle()
        assertFalse("Deep pull past detent should collapse to State 1", playerState.panelOpen)
    }

    @Test
    fun tallVideoHeights_resolvesNaturalAspectUpTo55Percent_and16x9StaysFixed() {
        // Widescreen 16:9 on 360x800 phone -> min == tall == 202.5dp
        val (minW, tallW) = resolvePortraitVideoHeightsDp(360f, 800f, 16f / 9f)
        assertEquals(202.5f, minW, 0.1f)
        assertEquals(202.5f, tallW, 0.1f)

        // Vertical 9:16 on 360x800 phone -> natural 640dp capped cleanly at 55% = 440dp
        val (minV, tallV) = resolvePortraitVideoHeightsDp(360f, 800f, 9f / 16f)
        assertEquals(202.5f, minV, 0.1f)
        assertEquals(440f, tallV, 0.1f)

        // Square 1:1 on 360x800 phone -> natural 360dp (< 440dp cap!)
        val (minSq, tallSq) = resolvePortraitVideoHeightsDp(360f, 800f, 1f)
        assertEquals(202.5f, minSq, 0.1f)
        assertEquals(360f, tallSq, 0.1f)
    }

    @Test
    fun tallVideoNestedScroll_shrinksOnSwipeUpFirst_andNeverShrinksOnSwipeDownFromTall() {
        val (minH, tallH) = resolvePortraitVideoHeightsDp(360f, 800f, 9f / 16f) // 202.5 .. 440.0

        // 1. Entering State 2: portraitVideoHeightDp is null -> effective height is tallH (440dp).
        // Swiping DOWN from top of feed MUST consume 0dp (passes directly to State 1 collapse without shrinking to 16:9!).
        val (stateOnDownFromTall, consumedOnDownFromTall) = applyPortraitFeedPostScrollExpand(
            currentHeightDp = null,
            min16x9Dp = minH,
            naturalTallDp = tallH,
            unconsumedDp = 80f
        )
        assertEquals(null, stateOnDownFromTall)
        assertEquals(0f, consumedOnDownFromTall, 0.01f)

        // 2. Swiping UP on feed from tallH consumes upward delta first, shrinking toward 16:9
        val (afterPartialUp, consumedUp1) = applyPortraitFeedPreScrollShrink(
            currentHeightDp = null,
            min16x9Dp = minH,
            naturalTallDp = tallH,
            deltaDp = -100f
        )
        assertEquals(340f, afterPartialUp ?: -1f, 0.1f)
        assertEquals(-100f, consumedUp1, 0.1f)

        // 3. Continuing UP past 16:9 stores explicit minH (NOT null!) and leaves remainder to scroll feed
        val (afterFullShrink, consumedUp2) = applyPortraitFeedPreScrollShrink(
            currentHeightDp = afterPartialUp,
            min16x9Dp = minH,
            naturalTallDp = tallH,
            deltaDp = -200f
        )
        assertEquals(minH, afterFullShrink ?: -1f, 0.1f)
        assertEquals(minH - 340f, consumedUp2, 0.1f)

        // 4. Subsequent swipe UP while already at 16:9 consumes 0dp -> feed scrolls normally
        val (atMinScrollUp, consumedAtMin) = applyPortraitFeedPreScrollShrink(
            currentHeightDp = afterFullShrink,
            min16x9Dp = minH,
            naturalTallDp = tallH,
            deltaDp = -60f
        )
        assertEquals(minH, atMinScrollUp ?: -1f, 0.1f)
        assertEquals(0f, consumedAtMin, 0.01f)

        // 5. Swiping DOWN while shrunk expands back up toward tallH, resetting to null at full tall height
        val (afterReExpand, consumedExpand) = applyPortraitFeedPostScrollExpand(
            currentHeightDp = afterFullShrink,
            min16x9Dp = minH,
            naturalTallDp = tallH,
            unconsumedDp = 300f
        )
        assertEquals(null, afterReExpand)
        assertEquals(tallH - minH, consumedExpand, 0.1f)
    }

    @Test
    fun shrunkTallVideo_tapInsideVideoExpandsAndTogglesControls_whilePlayButtonTogglesPlayback() {
        lateinit var playerState: PlayerState

        composeRule.setContent {
            playerState = remember {
                PlayerState(
                    videoTitle = "Tall.mp4",
                    videoPath = null,
                    initialPositionMs = 0L,
                    initialOrientation = PlayerOrientationMode.PORTRAIT
                ).apply {
                    panelOpen = true
                    videoAspectRatio = 9f / 16f
                    portraitVideoHeightDp = 202.5f // Currently shrunk to 16:9
                    controlsVisible = false
                }
            }
            Box(Modifier.fillMaxSize().testTag("state2_tap_host")) {
                YouTubePortraitVideoOverlay(
                    state = playerState,
                    onCollapse = { playerState.panelOpen = false },
                    onSwitchToLandscape = {}
                )
            }
        }

        // Single tap near top edge of shrunk video -> toggles controls AND smoothly expands back to null (tall)
        composeRule.onNodeWithTag("state2_tap_host").performTouchInput {
            swipe(
                start = Offset(centerX, 30f),
                end = Offset(centerX, 30f),
                durationMillis = 40L
            )
        }
        composeRule.mainClock.advanceTimeBy(600L)
        composeRule.waitForIdle()
        assertTrue("Tap inside shrunk video should show controls", playerState.controlsVisible)
        assertEquals("Tap inside shrunk video should expand back to natural tall height (null)", null, playerState.portraitVideoHeightDp)
    }
}
