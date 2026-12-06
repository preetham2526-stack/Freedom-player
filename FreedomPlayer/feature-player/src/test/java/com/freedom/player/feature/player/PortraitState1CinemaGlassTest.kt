package com.freedom.player.feature.player

import android.os.Build
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.freedom.player.core.playback.MpvChapter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.TIRAMISU], qualifiers = "w360dp-h800dp-xhdpi", manifest = Config.NONE)
class PortraitState1CinemaGlassTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun edgeSwipeZones_keepCenter72PercentClearForState2SwipeUp() {
        val w = 1080f
        val h = 2400f

        // Left 14% edge -> Brightness (3)
        assertEquals(
            3,
            resolvePortraitDragMode(
                xPx = w * 0.08f, yPx = h * 0.75f, widthPx = w, heightPx = h,
                totalDx = 0f, totalDy = -40f,
                enableSpeedSwipe = true, enableSeekSwipe = true, enableVolumeSwipe = true, enableBrightnessSwipe = true
            )
        )

        // Right 14% edge -> Volume (2)
        assertEquals(
            2,
            resolvePortraitDragMode(
                xPx = w * 0.92f, yPx = h * 0.75f, widthPx = w, heightPx = h,
                totalDx = 0f, totalDy = -40f,
                enableSpeedSwipe = true, enableSeekSwipe = true, enableVolumeSwipe = true, enableBrightnessSwipe = true
            )
        )

        // Bottom-left 20% and bottom-right 75% (previously stolen by brightness/volume) -> State 2 (5)
        assertEquals(
            5,
            resolvePortraitDragMode(
                xPx = w * 0.20f, yPx = h * 0.78f, widthPx = w, heightPx = h,
                totalDx = 0f, totalDy = -40f,
                enableSpeedSwipe = true, enableSeekSwipe = true, enableVolumeSwipe = true, enableBrightnessSwipe = true
            )
        )
        assertEquals(
            5,
            resolvePortraitDragMode(
                xPx = w * 0.75f, yPx = h * 0.78f, widthPx = w, heightPx = h,
                totalDx = 0f, totalDy = -40f,
                enableSpeedSwipe = true, enableSeekSwipe = true, enableVolumeSwipe = true, enableBrightnessSwipe = true
            )
        )
    }

    @Test
    fun bottomControls_hidesChaptersCompletelyWhenEmpty_andShowsPillWhenPresent() {
        lateinit var playerState: PlayerState

        composeRule.setContent {
            playerState = remember {
                PlayerState(
                    videoTitle = "Sample [1080p].mp4",
                    videoPath = null,
                    initialPositionMs = 0L,
                    initialOrientation = PlayerOrientationMode.PORTRAIT
                )
            }
            PortraitBottomControls(
                state = playerState,
                onSwitchToLandscape = {},
                latchedBars = PaddingValues(0.dp)
            )
        }

        // Empty chapters -> "No chapters" and "Chapters" must NOT appear
        composeRule.onNodeWithText("No chapters", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Chapters", substring = true).assertDoesNotExist()

        // Populate chapters -> chapter pill renders and tapping opens State 2 chapters sheet
        composeRule.runOnUiThread {
            playerState.chapters = listOf(MpvChapter("Intro", 0L), MpvChapter("Main Event", 60_000L))
        }
        composeRule.waitForIdle()

        val chapterNode = composeRule.onNodeWithText("Intro")
        chapterNode.assertIsDisplayed()
        chapterNode.performClick()
        assertTrue(playerState.panelOpen)
        assertTrue(playerState.isYouTubeChaptersSheetOpen)
        assertEquals("chapters", playerState.activePanelTab)
    }

    @Test
    fun topBar_showsCleanedTitleAndDecoderInState1_andHidesInState2() {
        lateinit var playerState: PlayerState

        composeRule.setContent {
            playerState = remember {
                PlayerState(
                    videoTitle = "Extreme Rules [1080p] (2012).webm",
                    videoPath = null,
                    initialPositionMs = 0L,
                    initialOrientation = PlayerOrientationMode.PORTRAIT
                ).apply {
                    videoAspectRatio = 16f / 9f
                }
            }
            PortraitTopBar(
                state = playerState,
                onBack = {},
                latchedBars = PaddingValues(0.dp)
            )
        }

        // Cleaned title removes [1080p] and (2012) tags, shows HW and 16:9
        composeRule.onNodeWithText("[1080p]", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Extreme Rules", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("16:9").assertIsDisplayed()
        composeRule.onNodeWithText("HW").assertIsDisplayed()

        // Switch to State 2 (panelOpen = true) -> State 1 inline metadata hides cleanly
        composeRule.runOnUiThread {
            playerState.panelOpen = true
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("16:9").assertDoesNotExist()
    }

    @Test
    fun portraitCapsuleScrubber_tracksZeroInsetAndDecouplesFromLandscapeSettings() {
        var seekedFraction = -1f

        composeRule.setContent {
            val state = remember {
                PlayerState(
                    videoTitle = "Sample.mp4",
                    videoPath = null,
                    initialPositionMs = 50_000L,
                    initialOrientation = PlayerOrientationMode.PORTRAIT
                ).apply {
                    durationMs = 100_000L
                    positionMs = 50_000L
                    // Landscape overrides must never crash or alter portrait scrubber layout
                    progressBarStyle = "mx"
                    progressBarThickness = "thick"
                    progressBarColor = "custom_FF0000"
                }
            }
            PortraitBottomControls(
                state = state,
                onSwitchToLandscape = {},
                latchedBars = PaddingValues(0.dp)
            )
            com.freedom.player.core.ui.components.PortraitCapsuleScrubber(
                progress = 0.25f,
                onSeek = { seekedFraction = it },
                chapterBoundaries = listOf(0.5f),
                barContainerHeight = 28.dp
            )
        }

        // Flush timestamps remain visible cleanly without landscape double-inset crowding
        composeRule.onNodeWithText("00:50").assertIsDisplayed()
        composeRule.onNodeWithText("01:40").assertIsDisplayed()

        // 0dp track inset means geometry spans [0f..widthPx] cleanly with zero margin loss
        val layout = com.freedom.player.core.ui.components.SeekbarTrackGeometry.compute(
            widthPx = 336f,
            currentProgress = 0.5f,
            chapterBoundaries = listOf(0.25f, 0.75f),
            bookmarkFractions = emptyList(),
            gapPx = 5f,
            trackInsetPx = 0f
        )
        assertEquals(0f, layout.segments.first().startX, 0.01f)
        assertEquals(336f, layout.segments.last().endX, 0.01f)
        assertEquals(168f, layout.thumbX, 0.01f)
        assertTrue(seekedFraction == -1f)
    }

    @Test
    fun dockedSettingsRouting_returnsToState1OnlyWhenOpenedFromState1() {
        val state = PlayerState(
            videoTitle = "Sample.mp4",
            videoPath = null,
            initialPositionMs = 0L,
            initialOrientation = PlayerOrientationMode.PORTRAIT
        )

        // Opened from State 1 (panelOpen = false) -> expands State 2 docked sheet and sets return flag
        state.openDockedSettingsFromPortraitState1(PlaybackMenuPage.ROOT)
        assertTrue(state.panelOpen)
        assertTrue(state.isYouTubeSettingsOpen)
        assertTrue(state.threeDotMenuOpen)
        assertTrue(state.returnToState1OnDockedSettingsDismiss)

        // Dismiss -> closes sheet and smoothly returns to State 1 (panelOpen = false)
        state.dismissDockedSettings()
        assertTrue(!state.panelOpen)
        assertTrue(!state.isYouTubeSettingsOpen)
        assertTrue(!state.threeDotMenuOpen)
        assertTrue(!state.returnToState1OnDockedSettingsDismiss)

        // Opened from State 2 (panelOpen = true) -> dismiss keeps State 2 open
        state.panelOpen = true
        state.openDockedSettingsFromPortraitState1(PlaybackMenuPage.AUDIO_EQUALIZER)
        assertEquals(PlaybackMenuPage.AUDIO_EQUALIZER, state.activeMenuPage)
        assertTrue(!state.returnToState1OnDockedSettingsDismiss)

        state.dismissDockedSettings()
        assertTrue("State 2 must stay open when dismissed after State 2 invocation", state.panelOpen)
        assertTrue(!state.isYouTubeSettingsOpen)
        assertEquals(PlaybackMenuPage.ROOT, state.activeMenuPage)
    }

    @Test
    fun portraitEdgeSwipeHuds_renderEdgeVolumeBrightnessAndSpeedValues() {
        composeRule.setContent {
            com.freedom.player.core.ui.components.PortraitEdgeSwipeHud(
                isVisible = true,
                type = com.freedom.player.core.ui.components.SwipeHudType.VOLUME,
                fraction = 0.6f,
                displayValue = "9"
            )
            com.freedom.player.core.ui.components.PortraitEdgeSwipeHud(
                isVisible = true,
                type = com.freedom.player.core.ui.components.SwipeHudType.BRIGHTNESS,
                fraction = 0.4f,
                displayValue = "6"
            )
            com.freedom.player.core.ui.components.PortraitEdgeSpeedHud(
                isVisible = true,
                fraction = 0.45f,
                displayValue = "1.5x"
            )
        }

        composeRule.onNodeWithText("9").assertIsDisplayed()
        composeRule.onNodeWithText("6").assertIsDisplayed()
        composeRule.onNodeWithText("1.5x").assertIsDisplayed()
    }
}
