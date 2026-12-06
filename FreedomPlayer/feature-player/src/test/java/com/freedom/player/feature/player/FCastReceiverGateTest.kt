package com.freedom.player.feature.player

import android.content.Context
import android.os.Build
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.network.NetworkPrivacyGate
import com.freedom.player.core.network.PrivacyModeBlockedException
import com.freedom.player.core.network.fcast.FCastReceiverManager
import com.freedom.player.core.ui.FreedomTheme
import com.freedom.player.core.ui.components.FCastReceiverHubContent
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.TIRAMISU], manifest = Config.NONE)
class FCastReceiverGateTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var receiverManager: FCastReceiverManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        receiverManager = FCastReceiverManager.getInstance(context)
        receiverManager.stopListening()
        NetworkPrivacyGate.setPrivacyMode(true)
    }

    @After
    fun tearDown() {
        receiverManager.stopListening()
        NetworkPrivacyGate.setPrivacyMode(true)
    }

    @Test
    fun appSettings_defaults_haveReceiverOptOut() {
        val defaults = AppSettings()
        assertFalse(defaults.fcastReceiverEnabled)
        assertFalse(defaults.fcastReceiverBackground)
        assertTrue(defaults.privacyMode)
    }

    @Test
    fun pairingHub_whenPrivacyOffAndReceiverOff_staysOffAndRequiresOptIn() {
        NetworkPrivacyGate.setPrivacyMode(false)
        var toggledTo: Boolean? = null

        composeRule.setContent {
            FreedomTheme {
                FCastReceiverHubContent(
                    privacyMode = false,
                    receiverEnabled = false,
                    backgroundListenEnabled = false,
                    deviceName = "",
                    onToggleReceiverEnabled = { toggledTo = it },
                    onToggleBackgroundListen = {},
                    onUpdateDeviceName = {},
                    isEmbeddedInSheet = true
                )
            }
        }

        composeRule.onNodeWithText("FCast Receiver is Off").assertIsDisplayed()
        composeRule.onNodeWithText("Turn On Receiver").assertIsDisplayed()
        assertFalse("Receiver must NOT auto-start when fcastReceiverEnabled is false", receiverManager.isListening)

        composeRule.onNodeWithText("Turn On Receiver").performClick()
        assertTrue(toggledTo == true)
    }

    @Test
    fun pairingHub_whenPrivacyOn_blocksReceiverEvenIfEnabled() {
        NetworkPrivacyGate.setPrivacyMode(true)

        composeRule.setContent {
            FreedomTheme {
                FCastReceiverHubContent(
                    privacyMode = true,
                    receiverEnabled = true,
                    backgroundListenEnabled = true,
                    deviceName = "",
                    onToggleReceiverEnabled = {},
                    onToggleBackgroundListen = {},
                    onUpdateDeviceName = {},
                    isEmbeddedInSheet = true
                )
            }
        }

        composeRule.onNodeWithText("Privacy Guard Active").assertIsDisplayed()
        assertFalse("Receiver must NOT listen while Privacy Mode is active", receiverManager.isListening)
    }

    @Test
    fun networkPrivacyGate_blocksAllRemoteSchemesAndAllowsLocalFiles() {
        NetworkPrivacyGate.setPrivacyMode(true)
        assertFalse(NetworkPrivacyGate.isAllowed())
        var threw = false
        try {
            NetworkPrivacyGate.assertAllowed("Test Operation")
        } catch (_: PrivacyModeBlockedException) {
            threw = true
        }
        assertTrue("assertAllowed must throw PrivacyModeBlockedException when Privacy Mode is ON", threw)

        assertTrue(NetworkPrivacyGate.isRemoteUri("http://192.168.1.5:8096/video.mp4"))
        assertTrue(NetworkPrivacyGate.isRemoteUri("https://example.com/stream.m3u8"))
        assertTrue(NetworkPrivacyGate.isRemoteUri("smb://nas/share/movie.mkv"))
        assertTrue(NetworkPrivacyGate.isRemoteUri("sftp://server/video.mp4"))
        assertTrue(NetworkPrivacyGate.isRemoteUri("webdav://cloud/video.mp4"))
        assertFalse(NetworkPrivacyGate.isRemoteUri("file:///storage/emulated/0/Movies/test.mp4"))
        assertFalse(NetworkPrivacyGate.isRemoteUri("content://media/external/video/media/42"))
        assertFalse(NetworkPrivacyGate.isRemoteUri("/storage/emulated/0/Download/clip.mp4"))
    }

    @Test
    fun receiverManager_stopListeningWhenIdle_updatesStateWithoutStartingDiscovery() {
        NetworkPrivacyGate.setPrivacyMode(true)
        receiverManager.stopListening()
        assertFalse(receiverManager.isListening)
        assertTrue(
            receiverManager.state.value == com.freedom.player.core.network.fcast.FCastReceiverState.OFFLINE_PRIVACY
        )

        NetworkPrivacyGate.setPrivacyMode(false)
        receiverManager.stopListening()
        assertFalse(receiverManager.isListening)
        assertTrue(
            receiverManager.state.value == com.freedom.player.core.network.fcast.FCastReceiverState.IDLE
        )
    }
}
