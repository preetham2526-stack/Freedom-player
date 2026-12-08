package com.freedom.player.feature.player

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.network.NetworkPrivacyGate
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SubtitleStyleAndNetworkTest {

    @After
    fun tearDown() {
        NetworkPrivacyGate.setPrivacyMode(true)
    }

    @Test
    fun `manual lift mode adds exact offset above baseline across all modes`() {
        val landscape = SubtitleStyleEngine.computeDynamicMarginY(
            baselineMarginY = 30,
            liftEnabled = true,
            liftMode = SubtitleStyleEngine.LIFT_MODE_MANUAL,
            manualLiftAmount = 80,
            controlsVisible = true,
            isPortrait = false,
            panelOpen = false,
            screenWidthDp = 800f,
            screenHeightDp = 400f,
            videoAspectRatio = 16f / 9f,
            bottomControlsHeightDp = 64f
        )
        assertEquals(110, landscape)

        val state2 = SubtitleStyleEngine.computeDynamicMarginY(
            baselineMarginY = 30,
            liftEnabled = true,
            liftMode = SubtitleStyleEngine.LIFT_MODE_MANUAL,
            manualLiftAmount = 80,
            controlsVisible = true,
            isPortrait = true,
            panelOpen = true,
            screenWidthDp = 400f,
            screenHeightDp = 800f,
            videoAspectRatio = 16f / 9f,
            bottomControlsHeightDp = 64f
        )
        assertEquals(110, state2)

        val controlsHidden = SubtitleStyleEngine.computeDynamicMarginY(
            baselineMarginY = 30,
            liftEnabled = true,
            liftMode = SubtitleStyleEngine.LIFT_MODE_MANUAL,
            manualLiftAmount = 80,
            controlsVisible = false,
            isPortrait = false,
            panelOpen = false,
            screenWidthDp = 800f,
            screenHeightDp = 400f,
            videoAspectRatio = 16f / 9f,
            bottomControlsHeightDp = 64f
        )
        assertEquals(30, controlsHidden)
    }

    @Test
    fun `auto lift mode clears seekbar in landscape and state 2`() {
        val landscape = SubtitleStyleEngine.computeDynamicMarginY(
            baselineMarginY = 30,
            liftEnabled = true,
            liftMode = SubtitleStyleEngine.LIFT_MODE_AUTO,
            manualLiftAmount = 80,
            controlsVisible = true,
            isPortrait = false,
            panelOpen = false,
            screenWidthDp = 800f,
            screenHeightDp = 400f,
            videoAspectRatio = 16f / 9f,
            bottomControlsHeightDp = 64f
        )
        assertTrue("Expected auto lift > baseline 30, got $landscape", landscape > 30)

        val state2 = SubtitleStyleEngine.computeDynamicMarginY(
            baselineMarginY = 30,
            liftEnabled = true,
            liftMode = SubtitleStyleEngine.LIFT_MODE_AUTO,
            manualLiftAmount = 80,
            controlsVisible = true,
            isPortrait = true,
            panelOpen = true,
            screenWidthDp = 400f,
            screenHeightDp = 800f,
            videoAspectRatio = 16f / 9f,
            bottomControlsHeightDp = 64f
        )
        assertTrue("Expected state 2 auto lift > baseline 30, got $state2", state2 > 30)
    }

    @Test
    fun `effective sub scale preserves user scale and scales down proportionally in state 2`() {
        assertEquals(1.2, SubtitleStyleEngine.computeEffectiveSubScale(1.2f, inState2 = false), 0.001)
        assertEquals(1.02, SubtitleStyleEngine.computeEffectiveSubScale(1.2f, inState2 = true), 0.001)
    }

    @Test
    fun `subtitle payload validator rejects html error pages and accepts real subtitles`() {
        assertFalse(isValidSubtitlePayload(ByteArray(0)))
        assertFalse(isValidSubtitlePayload("   ".toByteArray()))
        assertFalse(isValidSubtitlePayload("<!DOCTYPE html><html><body>403 Forbidden</body></html>".toByteArray()))
        assertFalse(isValidSubtitlePayload("<html><head><title>403</title></head></html>".toByteArray()))
        assertTrue(isValidSubtitlePayload("1\n00:00:01,000 --> 00:00:04,000\nHello world".toByteArray()))
        assertTrue(isValidSubtitlePayload("WEBVTT\n\n00:00:01.000 --> 00:00:04.000\nHello".toByteArray()))
    }

    @Test
    fun `subtitle mime types map accurately`() {
        assertEquals("application/x-subrip", subtitleMimeTypeForExtension("srt"))
        assertEquals("text/vtt", subtitleMimeTypeForExtension("vtt"))
        assertEquals("text/x-ssa", subtitleMimeTypeForExtension("ass"))
        assertEquals("text/plain", subtitleMimeTypeForExtension("txt"))
    }

    @Test
    fun `privacy gate blocks all online subtitle search and download paths`() = runBlocking {
        NetworkPrivacyGate.setPrivacyMode(true)
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dummyItem = OnlineSubtitle(
            fileName = "test.srt",
            language = "English",
            downloadUrl = "https://example.invalid/test.srt",
            format = "srt",
            downloads = 10
        )
        val dummyState = PlayerState(
            videoTitle = "Test",
            videoPath = "/sdcard/test.mp4",
            initialPositionMs = 0L
        )

        val osOutcome = searchOnlineSubtitlesWithStatus("Inception", "eng")
        assertTrue(osOutcome is SubtitleSearchOutcome.Error)

        val ytOutcome = searchYouTubeCaptionsWithStatus("Inception", "eng")
        assertTrue(ytOutcome is SubtitleSearchOutcome.Error)

        val directOutcome = executeOpenSubtitlesQueryWithStatus("Inception", "eng")
        assertTrue(directOutcome is SubtitleSearchOutcome.Error)

        assertFalse(downloadAndApplySubtitle(context, dummyItem, dummyState))
        assertFalse(downloadSubtitleOnly(context, dummyItem, dummyState))
    }

    @Test
    fun `rounded pill overlay falls back to mpv for bitmap and preserved ass tracks`() {
        assertTrue(SubtitleStyleEngine.isBitmapOrPreservedAss("hdmv_pgs_subtitle", "force"))
        assertTrue(SubtitleStyleEngine.isBitmapOrPreservedAss("dvd_subtitle", "force"))
        assertTrue(SubtitleStyleEngine.isBitmapOrPreservedAss("dvb_subtitle", "force"))
        assertTrue(SubtitleStyleEngine.isBitmapOrPreservedAss("ass", "no"))
        assertFalse(SubtitleStyleEngine.isBitmapOrPreservedAss("ass", "force"))
        assertFalse(SubtitleStyleEngine.isBitmapOrPreservedAss("subrip", "force"))
        assertFalse(SubtitleStyleEngine.isBitmapOrPreservedAss("webvtt", "no"))

        val pillSettings = AppSettings(subtitleBoxStyle = SubtitleStyleEngine.BOX_STYLE_PILL)
        assertTrue(SubtitleStyleEngine.shouldUseComposePillOverlay(pillSettings, isBitmapOrPreservedAss = false))
        assertFalse(SubtitleStyleEngine.shouldUseComposePillOverlay(pillSettings, isBitmapOrPreservedAss = true))

        val classicSettings = AppSettings(subtitleBoxStyle = SubtitleStyleEngine.BOX_STYLE_CLASSIC)
        assertFalse(SubtitleStyleEngine.shouldUseComposePillOverlay(classicSettings, isBitmapOrPreservedAss = false))
    }
}
