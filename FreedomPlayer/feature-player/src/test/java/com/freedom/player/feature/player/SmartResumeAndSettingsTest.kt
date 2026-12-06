package com.freedom.player.feature.player

import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.data.ResumePreference
import com.freedom.player.core.data.SettingsBackupManager
import com.freedom.player.core.data.SmartResume
import com.freedom.player.core.data.WatchState
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.getFreedomColors
import com.freedom.player.core.ui.settings.SettingsPlayerUISection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.TIRAMISU], qualifiers = "w722dp-h360dp-land", manifest = Config.NONE)
class SmartResumeAndSettingsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun smartResumeDecide_obeysGlobalModeAndIgnoresLegacyPerVideoOverride() {
        val partiallyWatchedWithLegacyResume = WatchState(
            positionMs = 120_000L,
            durationMs = 600_000L,
            isFinished = false,
            resumePreference = ResumePreference.ALWAYS_RESUME
        )
        val partiallyWatchedWithLegacyStartOver = WatchState(
            positionMs = 120_000L,
            durationMs = 600_000L,
            isFinished = false,
            resumePreference = ResumePreference.ALWAYS_START_OVER
        )

        // Global ASK must still ask even if legacy WatchState has ALWAYS_RESUME or ALWAYS_START_OVER
        assertTrue(
            SmartResume.decide(partiallyWatchedWithLegacyResume, SmartResume.MODE_ASK) is SmartResume.Decision.Ask
        )
        assertTrue(
            SmartResume.decide(partiallyWatchedWithLegacyStartOver, SmartResume.MODE_ASK) is SmartResume.Decision.Ask
        )

        // Global RESUME auto-resumes even if legacy WatchState has ALWAYS_START_OVER
        val resumeDecision = SmartResume.decide(partiallyWatchedWithLegacyStartOver, SmartResume.MODE_RESUME)
        assertTrue(resumeDecision is SmartResume.Decision.ResumeAutomatically)
        assertEquals(120_000L, (resumeDecision as SmartResume.Decision.ResumeAutomatically).watchState.positionMs)

        // Global START_OVER starts fresh even if legacy WatchState has ALWAYS_RESUME
        assertTrue(
            SmartResume.decide(partiallyWatchedWithLegacyResume, SmartResume.MODE_START_OVER) is SmartResume.Decision.StartFresh
        )

        // Guardrails remain intact: <15s, finished, and last 30s start fresh even in RESUME mode
        val under15s = WatchState(positionMs = 10_000L, durationMs = 600_000L, isFinished = false)
        val finished = WatchState(positionMs = 590_000L, durationMs = 600_000L, isFinished = true)
        val last30s = WatchState(positionMs = 580_000L, durationMs = 600_000L, isFinished = false)
        assertTrue(SmartResume.decide(under15s, SmartResume.MODE_RESUME) is SmartResume.Decision.StartFresh)
        assertTrue(SmartResume.decide(finished, SmartResume.MODE_RESUME) is SmartResume.Decision.StartFresh)
        assertTrue(SmartResume.decide(last30s, SmartResume.MODE_RESUME) is SmartResume.Decision.StartFresh)
    }

    @Test
    fun appSettingsBackupRoundTrip_preservesResumePlaybackMode() {
        val encoded = SettingsBackupManager.exportToJson(
            settings = AppSettings(resumePlaybackMode = SmartResume.MODE_RESUME)
        )
        val decoded = SettingsBackupManager.importFromJson(encoded).getOrThrow()
        assertEquals(SmartResume.MODE_RESUME, decoded.settings.resumePlaybackMode)
        assertEquals(SmartResume.MODE_ASK, AppSettings().resumePlaybackMode)
    }

    @Test
    fun inPlayerResumeCard_landscapeFullscreen_clampsWidthTo340dp() {
        val sampleWatchState = WatchState(positionMs = 120_000L, durationMs = 600_000L)
        composeTestRule.setContent {
            CompositionLocalProvider(LocalFreedomColors provides getFreedomColors("dark")) {
                Box(modifier = Modifier.fillMaxSize()) {
                    InPlayerResumeCard(
                        title = "Episode 04 — Very Long Sample Title That Should Truncate Cleanly",
                        watchState = sampleWatchState,
                        onCancel = {},
                        onStartOver = {},
                        onResume = {}
                    )
                }
            }
        }

        val bounds = composeTestRule.onNodeWithTag("smart_resume_card").getUnclippedBoundsInRoot()
        assertTrue(
            "Expected landscape InPlayerResumeCard width <= 341.dp, got ${bounds.width}",
            bounds.width <= 341.dp
        )
        composeTestRule.onNodeWithText("Do you wish to resume from where you stopped?").assertIsDisplayed()
        composeTestRule.onNodeWithText("Use by default").assertIsDisplayed()
        composeTestRule.onNodeWithText("START OVER").assertIsDisplayed()
        composeTestRule.onNodeWithText("RESUME").assertIsDisplayed()
    }

    @Test
    fun inPlayerResumeCard_landscapeSidepanelOpen_clampsWidthTo280dp() {
        val sampleWatchState = WatchState(positionMs = 120_000L, durationMs = 600_000L)
        composeTestRule.setContent {
            CompositionLocalProvider(LocalFreedomColors provides getFreedomColors("dark")) {
                Box(modifier = Modifier.fillMaxSize()) {
                    InPlayerResumeCard(
                        title = "Episode 05",
                        watchState = sampleWatchState,
                        onCancel = {},
                        onStartOver = {},
                        onResume = {},
                        videoWindowWidth = 400.dp
                    )
                }
            }
        }

        val bounds = composeTestRule.onNodeWithTag("smart_resume_card").getUnclippedBoundsInRoot()
        assertTrue(
            "Expected sidepanel InPlayerResumeCard width <= 281.dp, got ${bounds.width}",
            bounds.width <= 281.dp
        )
    }

    @Test
    fun settingsPlayerUiSection_resetPillRevertsGlobalResumeModeToAsk() {
        var currentSettings by mutableStateOf(AppSettings(resumePlaybackMode = SmartResume.MODE_RESUME))
        composeTestRule.setContent {
            CompositionLocalProvider(LocalFreedomColors provides getFreedomColors("dark")) {
                SettingsPlayerUISection(
                    appSettings = currentSettings,
                    onUpdateSettings = { currentSettings = it },
                    onNavigateSubpage = {},
                    onShowTimeoutDialog = {},
                    onShowQuickActionsStyleDialog = {},
                    onShowChaptersLayoutDialog = {},
                    onShowAspectModeDialog = {},
                    onShowVideoAdjustDialog = {},
                    onShowResumePlaybackDialog = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Resume Playback").assertIsDisplayed()
        composeTestRule.onNodeWithText("Always resume").assertIsDisplayed()
        composeTestRule.onNodeWithText("RESET").assertIsDisplayed().performClick()

        assertEquals(SmartResume.MODE_ASK, currentSettings.resumePlaybackMode)
        composeTestRule.onNodeWithText("Ask every time").assertIsDisplayed()
    }
}
