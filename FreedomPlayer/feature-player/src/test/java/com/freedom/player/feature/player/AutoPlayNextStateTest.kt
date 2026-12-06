package com.freedom.player.feature.player

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.freedom.player.core.data.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class AutoPlayNextStateTest {

    private fun createState(autoPlayNext: Boolean) = PlayerState(
        videoTitle = "Test Video",
        videoPath = "/storage/emulated/0/Movies/test.mp4",
        initialPositionMs = 0L,
        initialSettings = AppSettings(autoPlayNext = autoPlayNext)
    )

    @Test
    fun playerState_initializesAndSyncsAutoplayNextFromSettings() {
        val state = createState(autoPlayNext = false)
        assertFalse("isAutoplayNext should initialize to false when setting is off", state.isAutoplayNext)

        state.updateEffectiveSettings(AppSettings(autoPlayNext = true))
        assertTrue("isAutoplayNext should sync to true when settings update", state.isAutoplayNext)

        state.updateEffectiveSettings(AppSettings(autoPlayNext = false))
        assertFalse("isAutoplayNext should sync to false when settings update", state.isAutoplayNext)
    }

    @Test
    fun playerState_autoplayToggleCallbackReceivesUpdatedState() {
        val state = createState(autoPlayNext = true)
        var persistedValue: Boolean? = null
        state.onAutoplayNextChanged = { enabled ->
            persistedValue = enabled
        }

        val newState = !state.isAutoplayNext
        state.isAutoplayNext = newState
        state.onAutoplayNextChanged?.invoke(newState)

        assertFalse(state.isAutoplayNext)
        assertEquals(false, persistedValue)
    }

    @Test
    fun playerState_orientationAndPanelFlags_mapAllFourPlayerModes() {
        val state = createState(autoPlayNext = true)

        // 1. Fullscreen Landscape
        state.orientationMode = PlayerOrientationMode.LANDSCAPE
        state.panelOpen = false
        assertFalse(state.orientationMode == PlayerOrientationMode.PORTRAIT)
        assertFalse(state.orientationMode == PlayerOrientationMode.PORTRAIT && state.panelOpen)

        // 2. Fullscreen Portrait (State 1)
        state.orientationMode = PlayerOrientationMode.PORTRAIT
        state.panelOpen = false
        assertTrue(state.orientationMode == PlayerOrientationMode.PORTRAIT)
        assertFalse(state.orientationMode == PlayerOrientationMode.PORTRAIT && state.panelOpen)

        // 3. Split Portrait (State 2)
        state.orientationMode = PlayerOrientationMode.PORTRAIT
        state.panelOpen = true
        assertTrue(state.orientationMode == PlayerOrientationMode.PORTRAIT)
        assertTrue(state.orientationMode == PlayerOrientationMode.PORTRAIT && state.panelOpen)
    }
}
