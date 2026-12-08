package com.freedom.player.feature.player

import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.freedom.player.core.data.StudioActiveColorMode
import com.freedom.player.core.data.StudioActiveIndicator
import com.freedom.player.core.data.StudioLayoutConfig
import com.freedom.player.core.data.StudioPillContainerMode
import com.freedom.player.core.data.StudioPillGlowOverride
import com.freedom.player.core.data.StudioPillSpec
import com.freedom.player.core.data.StudioSection
import com.freedom.player.core.data.StudioToken
import com.freedom.player.core.data.StudioZoneId
import com.freedom.player.core.ui.FreedomTheme
import com.freedom.player.core.ui.components.CustomPillDesignerDialog
import com.freedom.player.core.ui.components.FreedomPill
import com.freedom.player.core.ui.components.PillRecipe
import com.freedom.player.core.ui.components.PillSpec
import com.freedom.player.core.ui.components.StudioActiveStateResolver
import com.freedom.player.core.ui.components.toDataPillSpec
import com.freedom.player.core.ui.components.toUiPillSpec
import com.freedom.player.core.ui.settings.StudioActiveStateControlsCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.TIRAMISU], qualifiers = "w800dp-h400dp-xhdpi", manifest = Config.NONE)
class StudioPillActiveStateTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `migration sets pill-on stateful tokens to NONE and FOLLOW_PILL while preserving frameless and explicit colors`() {
        val pillSubtitles = StudioToken(
            id = "subtitles",
            hasPill = true,
            pillContainerMode = StudioPillContainerMode.INHERIT,
            activeIndicatorStyle = StudioActiveIndicator.MORPH_FILL,
            activeIndicatorColor = "accent"
        )
        val framelessMute = StudioToken(
            id = "mute",
            hasPill = false,
            pillContainerMode = StudioPillContainerMode.FRAMELESS,
            activeIndicatorStyle = StudioActiveIndicator.CORNER_DOT,
            activeIndicatorColor = "amber"
        )
        val nestedSpeed = StudioToken(
            id = "speed",
            baseId = "speed",
            hasPill = true,
            activeIndicatorStyle = StudioActiveIndicator.ACCENT_TINT,
            activeIndicatorColor = "amber"
        )
        val chevron = StudioToken(
            id = "dropdown_chevron",
            hasPill = true,
            dropdownCenterTokens = listOf(nestedSpeed)
        )

        val legacyConfig = StudioLayoutConfig(
            headerButtonStyle = "glass",
            inPillActiveIndicatorMigrated = false,
            sections = listOf(
                StudioSection(
                    id = StudioZoneId.TOP_HEADER,
                    title = "Top Header",
                    tokens = listOf(pillSubtitles, framelessMute, chevron)
                )
            )
        )

        val migrated = legacyConfig.ensureMigrated()
        assertTrue(migrated.inPillActiveIndicatorMigrated)

        val migratedTokens = migrated.getTokensForZone(StudioZoneId.TOP_HEADER)
        val sub = migratedTokens.first { it.id == "subtitles" }
        val mute = migratedTokens.first { it.id == "mute" }
        val chev = migratedTokens.first { it.id == "dropdown_chevron" }
        val speed = chev.dropdownCenterTokens.first { it.id == "speed" }

        // Pill-ON tokens migrate to neutral icon + follow pill color
        assertEquals(StudioActiveIndicator.NONE, sub.activeIndicatorStyle)
        assertEquals(StudioActiveColorMode.FOLLOW_PILL, sub.activeIndicatorColor)

        // Frameless keeps its existing style and explicit color
        assertEquals(StudioActiveIndicator.CORNER_DOT, mute.activeIndicatorStyle)
        assertEquals("amber", mute.activeIndicatorColor)

        // Nested pill-ON token migrates style to NONE while keeping explicit amber color
        assertEquals(StudioActiveIndicator.NONE, speed.activeIndicatorStyle)
        assertEquals("amber", speed.activeIndicatorColor)

        // Subsequent ensureMigrated() preserves explicit user edits inside pills
        val userCustomized = migrated.withTokensForZone(
            StudioZoneId.TOP_HEADER,
            migratedTokens.map {
                if (it.id == "subtitles") it.copy(activeIndicatorStyle = StudioActiveIndicator.BASE_DASH) else it
            }
        )
        val afterSecondMigrate = userCustomized.ensureMigrated()
        assertEquals(
            StudioActiveIndicator.BASE_DASH,
            afterSecondMigrate.getTokensForZone(StudioZoneId.TOP_HEADER).first { it.id == "subtitles" }.activeIndicatorStyle
        )
    }

    @Test
    fun `active state resolver handles dynamic theme accent, per-token glow overrides, and shared vs independent colors`() {
        val azureAccent = Color(0xFF0A84FF)
        val emeraldAccent = Color(0xFF10B981)
        val masterSpec = PillRecipe.legitAppleDefault().copy(
            activeGlowEnabled = true,
            activeColorMode = StudioActiveColorMode.THEME_ACCENT
        )

        val inheritToken = StudioToken(
            id = "subtitles",
            activeIndicatorStyle = StudioActiveIndicator.CORNER_DOT,
            activeIndicatorColor = StudioActiveColorMode.FOLLOW_PILL,
            pillGlowOverride = StudioPillGlowOverride.INHERIT
        )

        // Dynamic theme accent propagates to both pillActiveColor and FOLLOW_PILL indicatorColor
        val azureVisuals = StudioActiveStateResolver.resolveActiveVisuals(
            token = inheritToken,
            spec = masterSpec,
            hasPill = true,
            isActive = true,
            isToggleable = true,
            themeAccent = azureAccent
        )
        val emeraldVisuals = StudioActiveStateResolver.resolveActiveVisuals(
            token = inheritToken,
            spec = masterSpec,
            hasPill = true,
            isActive = true,
            isToggleable = true,
            themeAccent = emeraldAccent
        )
        assertTrue(azureVisuals.pillGlowEnabled)
        assertEquals(azureAccent, azureVisuals.pillActiveColor)
        assertEquals(azureAccent, azureVisuals.indicatorColor)
        assertEquals(emeraldAccent, emeraldVisuals.pillActiveColor)
        assertEquals(emeraldAccent, emeraldVisuals.indicatorColor)

        // Per-token Glow OFF + custom pill color + independent icon color
        val calmCustomToken = StudioToken(
            id = "lock",
            pillGlowOverride = StudioPillGlowOverride.OFF,
            pillActiveColorMode = StudioActiveColorMode.CUSTOM,
            pillActiveColorHex = "#FF00FF",
            activeIndicatorStyle = StudioActiveIndicator.INVERT,
            activeIndicatorColor = StudioActiveColorMode.AMBER
        )
        val calmVisuals = StudioActiveStateResolver.resolveActiveVisuals(
            token = calmCustomToken,
            spec = masterSpec,
            hasPill = true,
            isActive = true,
            isToggleable = true,
            themeAccent = azureAccent
        )
        assertFalse(calmVisuals.pillGlowEnabled)
        assertTrue(calmVisuals.isInvertActive)
        assertEquals(StudioActiveStateResolver.AMBER, calmVisuals.indicatorColor)
        assertEquals(Color.Black, calmVisuals.resolveContentTint(1.0f))

        // ACCENT_TINT resolves content tint to indicatorColor
        val tintToken = inheritToken.copy(
            activeIndicatorStyle = StudioActiveIndicator.ACCENT_TINT,
            activeIndicatorColor = StudioActiveColorMode.RED
        )
        val tintVisuals = StudioActiveStateResolver.resolveActiveVisuals(
            token = tintToken,
            spec = masterSpec,
            hasPill = true,
            isActive = true,
            isToggleable = true,
            themeAccent = azureAccent
        )
        assertEquals(StudioActiveStateResolver.SIGNAL_RED, tintVisuals.indicatorColor)
        assertEquals(StudioActiveStateResolver.SIGNAL_RED, tintVisuals.resolveContentTint(1.0f))
    }

    @Test
    fun `pill spec round trips active glow fields through UI conversion`() {
        val original = StudioPillSpec(
            recipe = PillRecipe.LEGIT_APPLE_DEFAULT,
            activeGlowEnabled = false,
            activeColorMode = StudioActiveColorMode.CUSTOM,
            activeColorHex = "#FF8800",
            activeFillAlpha = 0.48f,
            activeBorderAlpha = 0.85f,
            activeGlowRadiusDp = 11f
        )
        val uiRoundTrip = original.toUiPillSpec().toDataPillSpec()
        assertFalse(uiRoundTrip.activeGlowEnabled)
        assertEquals(StudioActiveColorMode.CUSTOM, uiRoundTrip.activeColorMode)
        assertEquals("#FF8800", uiRoundTrip.activeColorHex)
        assertEquals(0.48f, uiRoundTrip.activeFillAlpha, 0.001f)
        assertEquals(0.85f, uiRoundTrip.activeBorderAlpha, 0.001f)
        assertEquals(11f, uiRoundTrip.activeGlowRadiusDp, 0.001f)
    }

    @Test
    fun `locked preset in CustomPillDesignerDialog still allows toggling glow OFF and changing glow color`() {
        var appliedSpec: com.freedom.player.core.ui.components.PillSpec? = null

        composeRule.setContent {
            FreedomTheme {
                CustomPillDesignerDialog(
                    initialSpec = PillRecipe.legitAppleDefault(),
                    isMasterDesigner = true,
                    masterPillsEnabled = true,
                    onApplyMaster = { spec, _ -> appliedSpec = spec },
                    onApply = { spec -> appliedSpec = spec },
                    onResetToMaster = {},
                    onDismiss = {}
                )
            }
        }

        // Open Style tab
        composeRule.onNodeWithText("🎨 Style").performScrollTo().performClick()
        composeRule.onNodeWithText("Active State & Pill Glow").performScrollTo().assertIsDisplayed()

        // Pick Amber glow color on locked preset
        composeRule.onNodeWithTag("active_glow_color_amber").performScrollTo().assertIsDisplayed().performClick()
        // Toggle Glow OFF
        composeRule.onNodeWithTag("active_glow_toggle").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Calm container (use icon indicators)").performScrollTo().assertIsDisplayed()

        // Apply Theme
        composeRule.onNodeWithText("Apply Theme").performClick()
        composeRule.runOnIdle {
            assertEquals(false, appliedSpec?.activeGlowEnabled)
            assertEquals(StudioActiveColorMode.AMBER, appliedSpec?.activeColorMode)
        }
    }

    @Test
    fun `StudioActiveStateControlsCard allows calm pill with in-pill Corner Dot and Glow OFF`() {
        var tokenState by mutableStateOf(
            StudioToken(
                id = "subtitles",
                hasPill = true,
                activeIndicatorStyle = StudioActiveIndicator.NONE,
                activeIndicatorColor = StudioActiveColorMode.FOLLOW_PILL
            )
        )

        composeRule.setContent {
            FreedomTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    StudioActiveStateControlsCard(
                        token = tokenState,
                        hasEffectivePill = true,
                        effectivePillSpec = PillRecipe.legitAppleDefault(),
                        showSimulateToggle = true,
                        onUpdateToken = { tokenState = it }
                    )
                }
            }
        }

        // Switch pill illumination to Glow OFF
        composeRule.onNodeWithText("Glow OFF").performScrollTo().performClick()
        // Open Icon Style Inside Pill dropdown and pick Corner Accent Dot
        composeRule.onNodeWithText("None (Keep Icon Neutral)").performScrollTo().performClick()
        composeRule.onNodeWithText("Corner Accent Dot").performScrollTo().performClick()

        composeRule.runOnIdle {
            assertEquals(StudioPillGlowOverride.OFF, tokenState.pillGlowOverride)
            assertEquals(StudioActiveIndicator.CORNER_DOT, tokenState.activeIndicatorStyle)
        }
    }

    @Test
    fun `FreedomPill renders cleanly across calm pill and halo or invert combinations`() {
        composeRule.setContent {
            FreedomPill(
                spec = PillRecipe.legitAppleDefault(),
                hasPill = true,
                isActive = true,
                activeColor = Color(0xFFF59E0B),
                glowEnabled = false,
                isInvertActive = false,
                isHaloRingActive = true,
                indicatorColor = Color(0xFFF59E0B)
            ) {}
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `acrylic presets preserve grain and contentColor across data round trip`() {
        val acrylicLightData = PillRecipe.acrylicLight().toDataPillSpec()
        assertEquals(0.06f, acrylicLightData.acrylicGrainAlpha, 0.001f)
        assertEquals("#FF111111", acrylicLightData.contentColorHex)

        val roundTripped = acrylicLightData.toUiPillSpec()
        assertEquals(0.06f, roundTripped.acrylicGrainAlpha, 0.001f)
        assertEquals(Color(0xFF111111), roundTripped.contentColor)
        assertEquals(Color(0xFF111111), roundTripped.resolveContentColor(hasPill = true))
        assertEquals(Color.White, roundTripped.resolveContentColor(hasPill = false))
    }

    @Test
    fun `light glass and auto-contrast pills resolve dark foreground tint`() {
        val appleLight = PillRecipe.legitAppleLight()
        val m3Efab = PillRecipe.legitAndroidM3Efab()
        val autoBright = PillSpec(fillColor = Color(0xFFF8FAFC), bgTopAlpha = 0.70f, bgBottomAlpha = 0.60f, contentColor = null)
        val autoDark = PillSpec(fillColor = Color(0xFF0F172A), bgTopAlpha = 0.70f, bgBottomAlpha = 0.60f, contentColor = null)

        assertEquals(Color(0xFF111111), appleLight.resolveContentColor(hasPill = true))
        assertEquals(Color(0xFF381E72), m3Efab.resolveContentColor(hasPill = true))
        assertEquals(Color(0xFF111111), autoBright.resolveContentColor(hasPill = true))
        assertEquals(Color.White, autoDark.resolveContentColor(hasPill = true))

        val visuals = StudioActiveStateResolver.resolveActiveVisuals(
            token = StudioToken(id = "subtitles", activeIndicatorStyle = StudioActiveIndicator.NONE),
            spec = appleLight,
            hasPill = true,
            isActive = false,
            isToggleable = true,
            themeAccent = Color(0xFF38BDF8)
        )
        assertEquals(Color(0xFF111111), visuals.resolveContentTint())
    }
}
