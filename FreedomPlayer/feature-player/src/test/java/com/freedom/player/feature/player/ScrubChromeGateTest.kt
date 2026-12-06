package com.freedom.player.feature.player

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.freedom.player.core.data.AppSettings
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ScrubChromeGateTest {

    private fun createTestState(enableThumbnailPreview: Boolean): PlayerState {
        return PlayerState(
            videoTitle = "Test Video",
            videoPath = null,
            initialPositionMs = 0L,
            initialSettings = AppSettings(
                enableSeekbarThumbnailPreview = enableThumbnailPreview
            )
        ).apply {
            durationMs = 120_000L
            isCasting = true // Avoids native MPVLib JNI calls in JVM unit tests
            onCastSeek = {}
            onCastPlayPause = {}
        }
    }

    @Test
    fun touchSwipeScrubbing_neverFadesChromeOrDimsScreen() {
        val stateWithPreviewOff = createTestState(enableThumbnailPreview = false)
        stateWithPreviewOff.isScrubbing = true
        assertFalse(
            "Touch-screen swipe scrubbing must NOT fade chrome when thumbnail preview is off",
            stateWithPreviewOff.shouldFadeChromeForScrub
        )

        val stateWithPreviewOn = createTestState(enableThumbnailPreview = true)
        stateWithPreviewOn.isScrubbing = true
        assertFalse(
            "Touch-screen swipe scrubbing must NOT fade chrome even when thumbnail preview is on",
            stateWithPreviewOn.shouldFadeChromeForScrub
        )
    }

    @Test
    fun seekbarScrubbing_fadesChromeOnlyWhenThumbnailPreviewEnabled() {
        val stateWithPreviewOff = createTestState(enableThumbnailPreview = false)
        stateWithPreviewOff.onSeekStarted()
        assertTrue(stateWithPreviewOff.isScrubbing)
        assertTrue(stateWithPreviewOff.isSeekbarScrubbing)
        assertFalse(
            "Seekbar scrubbing must NOT fade chrome or dim screen when thumbnail preview is off",
            stateWithPreviewOff.shouldFadeChromeForScrub
        )
        stateWithPreviewOff.onSeekEnded(0.5f)
        assertFalse(stateWithPreviewOff.isScrubbing)
        assertFalse(stateWithPreviewOff.isSeekbarScrubbing)

        val stateWithPreviewOn = createTestState(enableThumbnailPreview = true)
        stateWithPreviewOn.onSeekStarted()
        assertTrue(stateWithPreviewOn.isScrubbing)
        assertTrue(stateWithPreviewOn.isSeekbarScrubbing)
        assertTrue(
            "Seekbar scrubbing MUST fade chrome when thumbnail preview is on",
            stateWithPreviewOn.shouldFadeChromeForScrub
        )
        stateWithPreviewOn.onSeekEnded(0.5f)
        assertFalse(stateWithPreviewOn.isScrubbing)
        assertFalse(stateWithPreviewOn.isSeekbarScrubbing)
        assertFalse(stateWithPreviewOn.shouldFadeChromeForScrub)
    }

    @Test
    fun openFilmstripGallery_clearsSeekbarScrubbingState() {
        val state = createTestState(enableThumbnailPreview = true)
        state.onSeekStarted()
        assertTrue(state.shouldFadeChromeForScrub)

        state.openFilmstripGallery()
        assertTrue(state.isFilmstripGalleryOpen)
        assertFalse(state.isScrubbing)
        assertFalse(state.isSeekbarScrubbing)
        assertFalse(state.shouldFadeChromeForScrub)
    }
}
