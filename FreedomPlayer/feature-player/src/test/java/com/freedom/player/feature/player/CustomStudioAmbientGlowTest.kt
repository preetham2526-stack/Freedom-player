package com.freedom.player.feature.player

import android.os.Build
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.freedom.player.core.data.StudioLayoutConfig
import com.freedom.player.core.ui.FreedomTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.TIRAMISU], qualifiers = "w800dp-h360dp-xhdpi", manifest = Config.NONE)
class CustomStudioAmbientGlowTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun resolveStudioAmbientGlowColor_isIndependentOfPlayerAccent() {
        val coolCinema = resolveStudioAmbientGlowColor(
            StudioLayoutConfig(ambientGlowEnabled = true, ambientGlowMode = "cool_cinema")
        )
        val legacyAccentFallback = resolveStudioAmbientGlowColor(
            StudioLayoutConfig(ambientGlowEnabled = true, ambientGlowMode = "accent")
        )
        val warm = resolveStudioAmbientGlowColor(
            StudioLayoutConfig(ambientGlowEnabled = true, ambientGlowMode = "cinema_warm")
        )
        val daylight = resolveStudioAmbientGlowColor(
            StudioLayoutConfig(ambientGlowEnabled = true, ambientGlowMode = "cinema_daylight")
        )
        val custom = resolveStudioAmbientGlowColor(
            StudioLayoutConfig(
                ambientGlowEnabled = true,
                ambientGlowMode = "custom",
                ambientGlowColorHex = "#D500F9"
            )
        )

        assertEquals(Color(0xFF4FC3F7), coolCinema)
        assertEquals(Color(0xFF4FC3F7), legacyAccentFallback)
        assertEquals(Color(0xFFFFE0B2), warm)
        assertEquals(Color(0xFFE0F7FA), daylight)
        assertEquals(Color(0xFFD500F9), custom)
    }

    @Test
    fun computeLandscapeVideoBarInsets_calculatesExactPillarboxLetterboxAndZoom() {
        // 16:9 video on 20:9 (800x360) -> 640x360 video, 80dp left/right pillarbox, 0dp top/bottom
        val pillarbox = computeLandscapeVideoBarInsets(
            containerWidthDp = 800f,
            containerHeightDp = 360f,
            aspectMode = AspectMode.FIT,
            videoAspectRatio = 16f / 9f,
            videoZoom = 0.0
        )
        assertEquals(80f, pillarbox.leftBarDp, 0.5f)
        assertEquals(80f, pillarbox.rightBarDp, 0.5f)
        assertEquals(0f, pillarbox.topBarDp, 0.5f)
        assertEquals(0f, pillarbox.bottomBarDp, 0.5f)

        // 21:9 video on 16:9 (640x360) -> 640x274.28 video, 0dp left/right, ~42.85dp top/bottom
        val letterbox = computeLandscapeVideoBarInsets(
            containerWidthDp = 640f,
            containerHeightDp = 360f,
            aspectMode = AspectMode.FIT,
            videoAspectRatio = 21f / 9f,
            videoZoom = 0.0
        )
        assertEquals(0f, letterbox.leftBarDp, 0.5f)
        assertEquals(0f, letterbox.rightBarDp, 0.5f)
        assertEquals(42.85f, letterbox.topBarDp, 0.5f)
        assertEquals(42.85f, letterbox.bottomBarDp, 0.5f)

        // CROP & STRETCH -> 0dp bars everywhere
        val cropped = computeLandscapeVideoBarInsets(800f, 360f, AspectMode.CROP, 16f / 9f, 0.0)
        assertEquals(0f, cropped.leftBarDp, 0.01f)
        assertEquals(0f, cropped.topBarDp, 0.01f)

        val stretched = computeLandscapeVideoBarInsets(800f, 360f, AspectMode.STRETCH, 16f / 9f, 0.0)
        assertEquals(0f, stretched.leftBarDp, 0.01f)
        assertEquals(0f, stretched.topBarDp, 0.01f)

        // Zoomed in (videoZoom = 1.0 -> 2x scale) -> fills container, 0dp bars
        val zoomed = computeLandscapeVideoBarInsets(800f, 360f, AspectMode.FIT, 16f / 9f, 1.0)
        assertEquals(0f, zoomed.leftBarDp, 0.01f)
        assertEquals(0f, zoomed.topBarDp, 0.01f)

        // ORIGINAL_100 (video-unscaled) -> 0dp bars (skip glow to avoid mismatching native pixel size)
        val unscaled = computeLandscapeVideoBarInsets(800f, 360f, AspectMode.ORIGINAL_100, 16f / 9f, 0.0)
        assertEquals(0f, unscaled.leftBarDp, 0.01f)
        assertEquals(0f, unscaled.topBarDp, 0.01f)

        // Landscape sidebar squeeze mode (800dp -> 520dp, scale = 0.65):
        // 640x360 video scales proportionally to 416x234 -> 52dp left/right, 63dp top/bottom
        val squeezed = computeLandscapeVideoBarInsets(520f, 360f, AspectMode.FIT, 16f / 9f, 0.0, fullWidthDp = 800f)
        assertEquals(52f, squeezed.leftBarDp, 0.5f)
        assertEquals(63f, squeezed.topBarDp, 0.5f)
    }

    @Test
    fun resolveLandscapeVideoBarInsets_prefersLiveMpvOsdMarginsEvenIn100PercentMode() {
        // Even in ORIGINAL_100 (unscaled), live MPV osd-dimensions (160px margins at 2x density = 80dp)
        // must be honored so side bars still get ambient glow.
        val unscaledWithLiveMpvBars = resolveLandscapeVideoBarInsets(
            containerWidthDp = 800f,
            containerHeightDp = 360f,
            density = 2f,
            mpvOsdWidthPx = 1600,
            mpvOsdHeightPx = 720,
            mpvMarginLeftPx = 160,
            mpvMarginRightPx = 160,
            mpvMarginTopPx = 0,
            mpvMarginBottomPx = 0,
            aspectMode = AspectMode.ORIGINAL_100,
            videoAspectRatio = 16f / 9f,
            videoZoom = 0.0
        )
        assertEquals(80f, unscaledWithLiveMpvBars.leftBarDp, 0.1f)
        assertEquals(80f, unscaledWithLiveMpvBars.rightBarDp, 0.1f)
        assertEquals(0f, unscaledWithLiveMpvBars.topBarDp, 0.1f)

        // Squeeze mode scaling applied on top of live MPV margins
        val squeezedLive = resolveLandscapeVideoBarInsets(
            containerWidthDp = 520f,
            containerHeightDp = 360f,
            density = 2f,
            mpvOsdWidthPx = 1600,
            mpvOsdHeightPx = 720,
            mpvMarginLeftPx = 160,
            mpvMarginRightPx = 160,
            mpvMarginTopPx = 0,
            mpvMarginBottomPx = 0,
            aspectMode = AspectMode.FIT,
            videoAspectRatio = 16f / 9f,
            videoZoom = 0.0,
            fullWidthDp = 800f
        )
        assertEquals(52f, squeezedLive.leftBarDp, 0.5f)
        assertEquals(63f, squeezedLive.topBarDp, 0.5f)
    }

    @Test
    fun renderStudioAmbientGlowIfEnabled_respectsBarsAspectAndVisibility() {
        var configState by mutableStateOf(
            StudioLayoutConfig(ambientGlowEnabled = true, ambientGlowTarget = "sides", ambientGlowVisibility = "always")
        )
        var controlsVisibleState by mutableStateOf(false)
        var aspectModeState by mutableStateOf(AspectMode.FIT)

        composeRule.setContent {
            RenderStudioAmbientGlowIfEnabled(
                config = configState,
                controlsVisible = controlsVisibleState,
                aspectMode = aspectModeState,
                videoAspectRatio = 16f / 9f,
                videoZoom = 0.0
            )
        }

        // 16:9 FIT on 800x360 has 80dp pillarbox bars -> rendered
        composeRule.onNodeWithTag("studio_ambient_glow").assertIsDisplayed()

        // CROP has zero black bars -> never bleeds into video
        aspectModeState = AspectMode.CROP
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("studio_ambient_glow").assertDoesNotExist()

        // Back to FIT, but target = "letterbox" when there are no top/bottom bars -> hidden
        aspectModeState = AspectMode.FIT
        configState = configState.copy(ambientGlowTarget = "letterbox")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("studio_ambient_glow").assertDoesNotExist()

        // controls_only visibility
        configState = configState.copy(ambientGlowTarget = "sides", ambientGlowVisibility = "controls_only")
        controlsVisibleState = false
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("studio_ambient_glow").assertDoesNotExist()

        controlsVisibleState = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("studio_ambient_glow").assertIsDisplayed()
    }

    @Test
    fun landscapeRendersGlow_andPortraitModesDoNotRenderLandscapeToken() {
        val state = PlayerState(
            videoTitle = "Sample",
            videoPath = "/sdcard/sample.mp4",
            initialPositionMs = 0L
        ).apply {
            customStudioLayout = StudioLayoutConfig(
                ambientGlowEnabled = true,
                ambientGlowMode = "cool_cinema",
                ambientGlowTarget = "sides",
                ambientGlowVisibility = "always"
            )
            videoAspectRatio = 16f / 9f
            aspectMode = AspectMode.FIT
            controlsVisible = true
        }
        var activeMode by mutableStateOf("landscape")

        composeRule.setContent {
            FreedomTheme {
                when (activeMode) {
                    "landscape" -> LandscapeVideoChrome(
                        state = state,
                        onBack = {},
                        onSwitchToPortrait = {},
                        onAddBookmark = {},
                        latchedBars = PaddingValues()
                    )
                    "portrait_state1" -> PortraitVideoChrome(
                        state = state,
                        onBack = {},
                        onSwitchToLandscape = {},
                        latchedBars = PaddingValues()
                    )
                    else -> YouTubePortraitVideoOverlay(
                        state = state,
                        onCollapse = {},
                        onSwitchToLandscape = {}
                    )
                }
            }
        }

        // Landscape -> rendered
        composeRule.onNodeWithTag("studio_ambient_glow").assertIsDisplayed()

        // Portrait State 1 -> NOT rendered (to be built separately)
        activeMode = "portrait_state1"
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("studio_ambient_glow").assertDoesNotExist()

        // Portrait State 2 -> NOT rendered (to be built separately)
        activeMode = "portrait_state2"
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("studio_ambient_glow").assertDoesNotExist()
    }
}
