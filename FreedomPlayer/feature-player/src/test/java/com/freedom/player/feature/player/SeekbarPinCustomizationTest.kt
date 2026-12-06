package com.freedom.player.feature.player

import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.down
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.moveTo
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.up
import androidx.compose.ui.unit.dp
import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.data.NamedStudioPreset
import com.freedom.player.core.data.StudioLayoutConfig
import com.freedom.player.core.data.StudioPresetHelper
import com.freedom.player.core.ui.components.FreedomProgressBar
import com.freedom.player.core.ui.components.SeekbarPinDefaults
import com.freedom.player.core.ui.components.SeekbarPinDialog
import com.freedom.player.core.ui.components.formatSeekbarPinSummary
import com.freedom.player.core.ui.components.isCircularPinSeekbarStyle
import com.freedom.player.core.ui.components.parseSeekbarPinRadiusDp
import com.freedom.player.core.ui.components.resolveSeekbarPinColor
import com.freedom.player.core.ui.settings.SettingsSeekbarSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.TIRAMISU], qualifiers = "w800dp-h400dp-xhdpi", manifest = Config.NONE)
class SeekbarPinCustomizationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `circular pin eligibility matches only the 7 circular seekbar styles`() {
        val circular = listOf("youtube", "mpv-android", "mpv_android", "capsule", "capsule_groove", "infuse", "flow", "minimal", "gradient", "")
        circular.forEach { style ->
            assertTrue("Expected $style to support circular pin", isCircularPinSeekbarStyle(style))
        }

        val nonCircular = listOf("mx", "MX", "mpv", "m3_wavy", "ruler")
        nonCircular.forEach { style ->
            assertFalse("Expected $style to exclude circular pin customization", isCircularPinSeekbarStyle(style))
        }
    }

    @Test
    fun `pin radius parsing handles auto hidden zero and range clamping`() {
        assertNull(parseSeekbarPinRadiusDp("auto", 0f, 14f))
        assertEquals(0f, parseSeekbarPinRadiusDp("0.0", 0f, 14f)!!, 0.001f)
        assertEquals(14f, parseSeekbarPinRadiusDp("99.0", 0f, 14f)!!, 0.001f)
        assertEquals(4f, parseSeekbarPinRadiusDp("1.0", 4f, 20f)!!, 0.001f)
        assertEquals(20f, parseSeekbarPinRadiusDp("40.0", 4f, 20f)!!, 0.001f)
    }

    @Test
    fun `pin color resolution supports auto track white accent and custom hex`() {
        val styleDefault = Color.White
        val track = Color.Red
        val accent = Color.Cyan

        assertEquals(styleDefault, resolveSeekbarPinColor("auto", styleDefault, track, accent))
        assertEquals(track, resolveSeekbarPinColor("track", styleDefault, track, accent))
        assertEquals(Color.White, resolveSeekbarPinColor("white", styleDefault, track, accent))
        assertEquals(accent, resolveSeekbarPinColor("accent", styleDefault, track, accent))
        assertEquals(Color(0xFFFF6D00), resolveSeekbarPinColor("#FF6D00", styleDefault, track, accent))
        assertEquals(styleDefault, resolveSeekbarPinColor("#INVALID", styleDefault, track, accent))
    }

    @Test
    fun `AppSettings and StudioLayoutConfig sync and preserve backward compatibility`() {
        val legacyPreset = StudioPresetHelper.importFromJson("""{"name":"Legacy","config":{"progressBarStyle":"youtube"}}""")
        assertNotNull(legacyPreset)
        assertEquals("auto", legacyPreset!!.config.progressBarPinStyle)
        assertEquals("auto", legacyPreset.config.progressBarPinSize)
        assertEquals("auto", legacyPreset.config.progressBarPinExcitedSize)
        assertEquals("auto", legacyPreset.config.progressBarPinColorHex)

        val customized = AppSettings(
            progressBarPinStyle = "ring",
            progressBarPinSize = "5.5",
            progressBarPinExcitedSize = "12.0",
            progressBarPinColor = "#FF4081"
        )
        val config = StudioLayoutConfig(
            progressBarPinStyle = "",
            progressBarPinSize = "",
            progressBarPinExcitedSize = "",
            progressBarPinColorHex = ""
        ).withExperienceFrom(customized)

        assertEquals("ring", config.progressBarPinStyle)
        assertEquals("5.5", config.progressBarPinSize)
        assertEquals("12.0", config.progressBarPinExcitedSize)
        assertEquals("#FF4081", config.progressBarPinColorHex)

        val exportedJson = StudioPresetHelper.exportToJson(NamedStudioPreset(name = "CustomPin", config = config))
        val reimported = StudioPresetHelper.importFromJson(exportedJson)
        assertNotNull(reimported)
        assertEquals("ring", reimported!!.config.progressBarPinStyle)
        assertEquals("5.5", reimported.config.progressBarPinSize)
        assertEquals("12.0", reimported.config.progressBarPinExcitedSize)
        assertEquals("#FF4081", reimported.config.progressBarPinColorHex)

        val roundTrip = config.applyTo(AppSettings())
        assertEquals("ring", roundTrip.progressBarPinStyle)
        assertEquals("5.5", roundTrip.progressBarPinSize)
        assertEquals("12.0", roundTrip.progressBarPinExcitedSize)
        assertEquals("#FF4081", roundTrip.progressBarPinColor)
    }

    @Test
    fun `FreedomProgressBar renders and scrubs cleanly across circular styles with custom pin`() {
        val styles = listOf("youtube", "mpv-android", "capsule", "infuse", "flow", "minimal", "gradient")
        val pinStyles = listOf(
            SeekbarPinDefaults.PIN_STYLE_SOLID,
            SeekbarPinDefaults.PIN_STYLE_BORDERED,
            SeekbarPinDefaults.PIN_STYLE_RING,
            SeekbarPinDefaults.PIN_STYLE_HALO
        )

        val activeSeekStyle = mutableStateOf(styles.first())
        val activePinStyle = mutableStateOf(pinStyles.first())
        val activePreviewExcited = mutableStateOf(true)
        var lastEnded = -1f

        composeRule.setContent {
            Box(modifier = Modifier.width(300.dp)) {
                FreedomProgressBar(
                    progress = 0.25f,
                    onSeek = {},
                    onSeekEnded = { lastEnded = it },
                    style = activeSeekStyle.value,
                    thicknessMode = "medium",
                    pinStyle = activePinStyle.value,
                    pinSizeMode = "0.0",
                    pinExcitedSizeMode = "14.0",
                    pinColorMode = "#FF4081",
                    previewExcited = activePreviewExcited.value,
                    modifier = Modifier.testTag("seekbar_pin")
                )
            }
        }

        styles.forEachIndexed { idx, seekStyle ->
            activeSeekStyle.value = seekStyle
            activePinStyle.value = pinStyles[idx % pinStyles.size]
            activePreviewExcited.value = idx % 2 == 0
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("seekbar_pin").performTouchInput {
                down(center)
                moveTo(Offset(left, centerY))
                up()
            }
            composeRule.waitForIdle()
            assertEquals("Expected 0% seek for $seekStyle", 0f, lastEnded, 0.01f)

            composeRule.onNodeWithTag("seekbar_pin").performTouchInput {
                down(center)
                moveTo(Offset(right, centerY))
                up()
            }
            composeRule.waitForIdle()
            assertEquals("Expected 100% seek for $seekStyle", 1f, lastEnded, 0.01f)
        }
    }

    @Test
    fun `SettingsSeekbarSection shows pin row for circular style and hides for mx mpv m3_wavy ruler`() {
        val currentStyle = mutableStateOf("youtube")

        composeRule.setContent {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                SettingsSeekbarSection(
                    appSettings = AppSettings(progressBarStyle = currentStyle.value),
                    onUpdateSettings = {},
                    onShowProgressStyleDialog = {},
                    onShowProgressThicknessDialog = {},
                    onShowProgressColorDialog = {},
                    onShowProgressPinDialog = {},
                    onShowScrubbingEngineDialog = {},
                    onShowMpvSeekPrecisionDialog = {},
                    onShowFilmstripStyleDialog = {}
                )
            }
        }
        composeRule.onNodeWithText("Seekbar Pin (Landscape)").performScrollTo().assertIsDisplayed()

        listOf("mx", "mpv", "m3_wavy", "ruler").forEach { hiddenStyle ->
            currentStyle.value = hiddenStyle
            composeRule.waitForIdle()
            composeRule.onAllNodesWithText("Seekbar Pin (Landscape)").assertCountEquals(0)
        }
    }

    @Test
    fun `SeekbarPinDialog updates pin style color and applies cleanly`() {
        var appliedStyle = ""
        var appliedRest = ""
        var appliedExcited = ""
        var appliedColor = ""

        composeRule.setContent {
            SeekbarPinDialog(
                initialPinStyle = "auto",
                initialPinSize = "auto",
                initialPinExcitedSize = "auto",
                initialPinColor = "auto",
                seekbarStyle = "youtube",
                seekbarThickness = "medium",
                trackAccentColor = Color.Red,
                onApply = { s, r, e, c ->
                    appliedStyle = s
                    appliedRest = r
                    appliedExcited = e
                    appliedColor = c
                },
                onDismiss = {}
            )
        }

        composeRule.onNodeWithText("Hollow Ring").performScrollTo().performClick()
        composeRule.onNodeWithText("White").performScrollTo().performClick()
        composeRule.onNodeWithText("Excited").performClick()
        composeRule.onNodeWithText("Apply").performClick()

        assertEquals("ring", appliedStyle)
        assertEquals("auto", appliedRest)
        assertEquals("auto", appliedExcited)
        assertEquals("white", appliedColor)
        assertEquals("Hollow Ring • White", formatSeekbarPinSummary(appliedStyle, appliedRest, appliedExcited, appliedColor))
    }
}
