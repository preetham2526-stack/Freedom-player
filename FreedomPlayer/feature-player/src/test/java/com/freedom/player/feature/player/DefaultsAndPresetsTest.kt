package com.freedom.player.feature.player

import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.data.SettingsBackupManager
import com.freedom.player.core.data.StudioLayoutConfig
import com.freedom.player.core.data.StudioTemplates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultsAndPresetsTest {

    @Test
    fun appSettingsDefaultsMatchAgreedValues() {
        val defaults = AppSettings()
        assertEquals("dark", defaults.appTheme)
        assertTrue(defaults.showStartupAnimation)
        assertFalse(defaults.showRecentTab)
        assertEquals("local,network,playlist,settings", defaults.bottomNavTabsEnabled)
        assertEquals("squeeze", defaults.chaptersPanelLayout)
        assertTrue(defaults.enableSeekbarThumbnailPreview)
        assertEquals("mpv", defaults.scrubbingEngine)
        assertEquals("fast", defaults.mpvSeekPrecision)
        assertFalse(defaults.hapticFeedback)
        assertFalse(defaults.hapticSeek)
        assertFalse(defaults.hapticSeekbar)
        assertFalse(defaults.hapticVolumeBrightness)
        assertFalse(defaults.hapticLock)
        assertTrue(defaults.autoPlayNext)
        assertTrue(defaults.subtitlesEnabledByDefault)
        assertTrue(defaults.privacyMode)
        assertEquals(StudioTemplates.DEFAULT_PRESET_NAME, defaults.activePresetName)
    }

    @Test
    fun studioLayoutConfigRoundTripsExperienceAndPortraitFields() {
        val custom = AppSettings(
            quickActionsStyle = "header_dropdown",
            chaptersPanelLayout = "overlay",
            portraitSwipeDownAction = "minimize_miniplayer",
            swipeOverlayContainerMode = "studio_pill",
            hapticFeedback = true,
            autoPlayNext = false
        )
        val layout = StudioLayoutConfig().withExperienceFrom(custom)
        assertEquals("header_dropdown", layout.quickActionsStyle)
        assertEquals("overlay", layout.chaptersPanelLayout)
        assertEquals("minimize_miniplayer", layout.portraitSwipeDownAction)
        assertEquals("studio_pill", layout.swipeOverlayContainerMode)

        val applied = layout.applyTo(AppSettings())
        assertEquals("header_dropdown", applied.quickActionsStyle)
        assertEquals("overlay", applied.chaptersPanelLayout)
        assertEquals("minimize_miniplayer", applied.portraitSwipeDownAction)
        assertEquals("studio_pill", applied.swipeOverlayContainerMode)
        assertTrue(applied.hapticFeedback)
        assertFalse(applied.autoPlayNext)
    }

    @Test
    fun factoryPresetProtectionAndBlankInheritance() {
        assertTrue(StudioTemplates.isFactoryPreset(StudioTemplates.PRESET_PILL_YOUTUBE))
        assertTrue(StudioTemplates.isFactoryPreset(StudioTemplates.PRESET_CLEAN_YOUTUBE))
        assertTrue(StudioTemplates.isFactoryPreset(StudioTemplates.PRESET_LEGACY_MX))
        assertTrue(StudioTemplates.isFactoryPreset(StudioTemplates.PRESET_MODERN_MX))
        assertTrue(StudioTemplates.isFactoryPreset(StudioTemplates.PRESET_BLANK))
        assertFalse(StudioTemplates.isFactoryPreset("Eno"))
        assertFalse(StudioTemplates.isFactoryPreset("Apple Pill"))
        assertFalse(StudioTemplates.isFactoryPreset("Reputation"))
        assertFalse(StudioTemplates.isFactoryPreset("My Custom Layout"))

        val userSettings = AppSettings(hapticFeedback = true, quickActionsStyle = "header_dropdown")
        val blank = StudioTemplates.cloneBlank(userSettings)
        assertTrue(blank.sections.isEmpty())
        assertTrue(blank.scrims.isEmpty())
        assertTrue(blank.hapticFeedback)
        assertEquals("header_dropdown", blank.quickActionsStyle)
    }

    @Test
    fun backupRoundTripsUpdatedDefaultsAndPresets() {
        val settings = AppSettings(activePresetName = StudioTemplates.PRESET_CLEAN_YOUTUBE)
        val json = SettingsBackupManager.exportToJson(settings)
        val imported = SettingsBackupManager.importFromJson(json).getOrThrow()
        assertEquals(StudioTemplates.PRESET_CLEAN_YOUTUBE, imported.settings.activePresetName)
        assertEquals("mpv", imported.settings.scrubbingEngine)
        assertTrue(imported.settings.autoPlayNext)
    }

    @Test
    fun switchingPresetsReplacesAllExperienceFieldsWithoutLeakingPreviousPreset() {
        val presetA = StudioLayoutConfig(
            showStatusBarInPlayer = false,
            showNavBarInPlayer = false,
            swipeOverlayStyle = "vertical_minimal",
            swipeOverlayContainerMode = "frameless",
            customVolumeColorHex = "#AADCD3",
            customBrightnessColorHex = "#FF0523",
            controlsTimeoutSeconds = 5,
            controlsAnimation = "instant",
            hapticFeedback = true
        )
        val presetB = StudioLayoutConfig(
            showStatusBarInPlayer = true,
            showNavBarInPlayer = true,
            swipeOverlayStyle = "vertical_default",
            swipeOverlayContainerMode = "default",
            customVolumeColorHex = "",
            customBrightnessColorHex = "",
            controlsTimeoutSeconds = 3,
            controlsAnimation = "fade",
            hapticFeedback = false
        )

        val afterA = presetA.applyTo(AppSettings()).copy(customStudioLayout = presetA, activePresetName = "Preset A")
        assertFalse(afterA.showStatusBarInPlayer)
        assertEquals("vertical_minimal", afterA.swipeOverlayStyle)
        assertEquals("frameless", afterA.swipeOverlayContainerMode)
        assertEquals("#AADCD3", afterA.customVolumeColorHex)

        // Switching to Preset B must overwrite all Preset A values cleanly
        val afterB = presetB.ensureMigrated().withEnforcedIndestructibles().let { migrated ->
            migrated.applyTo(afterA).copy(customStudioLayout = migrated, activePresetName = "Preset B")
        }
        assertTrue(afterB.showStatusBarInPlayer)
        assertTrue(afterB.showNavBarInPlayer)
        assertEquals("vertical_default", afterB.swipeOverlayStyle)
        assertEquals("default", afterB.swipeOverlayContainerMode)
        assertEquals("", afterB.customVolumeColorHex)
        assertEquals("", afterB.customBrightnessColorHex)
        assertEquals(3, afterB.controlsTimeoutSeconds)
        assertEquals("fade", afterB.controlsAnimation)
        assertFalse(afterB.hapticFeedback)

        // PlayerState.syncUiFromSettings must also reflect every switched field immediately
        val playerState = PlayerState(
            videoTitle = "Test",
            videoPath = null,
            initialPositionMs = 0L,
            initialSettings = afterA
        )
        assertFalse(playerState.showStatusBarInPlayer)
        assertEquals("vertical_minimal", playerState.swipeOverlayStyle)
        assertEquals("Preset A", playerState.activePresetName)

        playerState.syncUiFromSettings(afterB)
        assertTrue(playerState.showStatusBarInPlayer)
        assertTrue(playerState.showNavBarInPlayer)
        assertEquals("vertical_default", playerState.swipeOverlayStyle)
        assertEquals("default", playerState.swipeOverlayContainerMode)
        assertEquals("", playerState.effectiveSettings.customVolumeColorHex)
        assertEquals("", playerState.effectiveSettings.customBrightnessColorHex)
        assertEquals(3, playerState.controlsTimeoutSeconds)
        assertEquals("fade", playerState.controlsAnimation)
        assertFalse(playerState.hapticFeedback)
        assertEquals("Preset B", playerState.activePresetName)
    }
}
