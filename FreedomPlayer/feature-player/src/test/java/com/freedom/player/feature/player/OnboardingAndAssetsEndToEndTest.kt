package com.freedom.player.feature.player

import android.content.Context
import android.os.Build
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.data.MediaLibraryStore
import com.freedom.player.core.data.NamedStudioPreset
import com.freedom.player.core.data.StudioTemplates
import kotlinx.coroutines.runBlocking
import com.freedom.player.core.ui.FreedomTheme
import com.freedom.player.core.ui.onboarding.OnboardingTourScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.TIRAMISU], qualifiers = "w400dp-h850dp-xhdpi")
class OnboardingAndAssetsEndToEndTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun allBundledFactoryAndExtraSeedPresetsLoadCleanly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        StudioTemplates.init(context)

        assertEquals(4, StudioTemplates.FACTORY_PRESETS.size)
        StudioTemplates.FACTORY_PRESETS.forEach { meta ->
            val config = StudioTemplates.loadFactoryPreset(meta.name, context)
            assertTrue("${meta.name} should have sections", config.sections.isNotEmpty())
            assertFalse("${meta.name} haptics should be off", config.hapticFeedback)
            assertEquals("${meta.name} scrubbing should be mpv", "mpv", config.scrubbingEngine)
            assertTrue("${meta.name} autoPlayNext should be on", config.autoPlayNext)
            assertTrue("${meta.name} subtitlesEnabledByDefault should be on", config.subtitlesEnabledByDefault)
            assertEquals("${meta.name} chaptersPanelLayout should be squeeze", "squeeze", config.chaptersPanelLayout)
        }

        val extraSeeds = StudioTemplates.loadExtraSeedPresets(context)
        assertEquals(listOf("Eno", "Apple Pill", "Reputation"), extraSeeds.map { it.name })
        extraSeeds.forEach { seed ->
            assertTrue("${seed.name} should have sections", seed.config.sections.isNotEmpty())
        }
    }

    @Test
    fun storeSeedsExtraPresetsOnceOnUpgradeAndPersistsDeletions() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        StudioTemplates.init(context)
        val prefs = context.getSharedPreferences("freedom_fast_settings", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        MediaLibraryStore.cachedAppSettings = null

        val store = MediaLibraryStore(context)
        val existingCustom = NamedStudioPreset(
            name = "My User Layout",
            config = StudioTemplates.clonePillYouTube(context)
        )
        store.saveSavedStudioPresets(listOf(existingCustom))

        // On upgrade (flag not yet set), getSavedStudioPresets appends Eno, Apple Pill, Reputation once
        val afterSeed = store.getSavedStudioPresets()
        assertEquals(
            listOf("My User Layout", "Eno", "Apple Pill", "Reputation"),
            afterSeed.map { it.name }
        )

        // Deleting a seeded preset or clearing all presets must persist and never re-seed
        store.setAppSettings(AppSettings(savedStudioPresets = emptyList()))
        val afterClear = store.getSavedStudioPresets()
        assertTrue("Deleted seeded presets must stay deleted", afterClear.isEmpty())
    }

    @Test
    fun freshMediaLibraryStoreInitializesPillYouTubeAndOnboardingFlag() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        MediaLibraryStore.cachedAppSettings = null
        val store = MediaLibraryStore.getInstance(context)

        assertFalse(store.hasCompletedOnboarding())
        val initial = store.getInitialAppSettings()
        assertEquals(StudioTemplates.DEFAULT_PRESET_NAME, initial.activePresetName)
        assertNotNull(initial.customStudioLayout)
        assertTrue(initial.customStudioLayout!!.sections.isNotEmpty())

        store.setOnboardingCompleted(true)
        assertTrue(store.hasCompletedOnboarding())
    }

    @Test
    fun onboardingTour_full4StepWalkthroughEmitsSelectedThemePrivacyAndPreset() {
        var capturedTheme: String? = null
        var capturedPrivacy: Boolean? = null
        var capturedPreset: String? = null

        composeRule.setContent {
            FreedomTheme(themeKey = "dark") {
                OnboardingTourScreen(
                    appSettings = AppSettings(),
                    hasMediaPermission = true,
                    onRequestMediaPermission = {},
                    hasNotificationPermission = true,
                    onRequestNotificationPermission = {},
                    onCompleteTour = { theme, privacy, preset ->
                        capturedTheme = theme
                        capturedPrivacy = privacy
                        capturedPreset = preset
                    },
                    onSkipTour = {}
                )
            }
        }

        // Step 0: Welcome
        composeRule.onNodeWithText("Meet\nFreedomPlayer.").assertIsDisplayed()
        composeRule.onNodeWithText("Continue").performClick()

        // Step 1: Permissions, Privacy & Theme
        composeRule.onNodeWithText("Access & Style.").assertIsDisplayed()
        composeRule.onNodeWithText("OLED Black").performClick()
        composeRule.onNodeWithText("Continue").performClick()

        // Step 2: Preset Picker
        composeRule.onNodeWithText("Pick Your\nPlayer Preset.").assertIsDisplayed()
        composeRule.onNodeWithText("Modern MX Player").assertIsDisplayed()
        composeRule.onNodeWithText("Youtube Clean").performClick()
        composeRule.onNodeWithText("Continue").performClick()

        // Step 3: Power Tips & Start
        composeRule.onNodeWithText("You're All Set.").assertIsDisplayed()
        composeRule.onNodeWithText("Start Watching").performClick()

        composeRule.waitForIdle()
        assertEquals("oled", capturedTheme)
        assertEquals(true, capturedPrivacy)
        assertEquals("Youtube Clean", capturedPreset)
    }
}
