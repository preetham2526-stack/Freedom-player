package com.freedom.player.feature.player

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.freedom.player.feature.player.miniplayer.NewPipeSlidingPlayerHost
import com.freedom.player.feature.player.miniplayer.SlidingPlayerStage
import com.freedom.player.feature.player.miniplayer.rememberSlidingPlayerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.TIRAMISU], qualifiers = "w360dp-h800dp-xhdpi", manifest = Config.NONE)
class NewPipeMiniplayerDockingTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun collapsedMiniplayer_isVisibleAboveBottomRibbon_andDoesNotBlockRibbonOrFeedTouches() {
        var bottomRibbonClicks = 0
        var topFeedClicks = 0
        var playerContentClicks = 0
        var togglePlayClicks = 0
        var expandClicks = 0

        var navBarBottomDp = 0.dp
        var hostHeightDp = 0.dp

        composeRule.setContent {
            val density = LocalDensity.current
            navBarBottomDp = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
            val state = rememberSlidingPlayerState(initialStage = SlidingPlayerStage.COLLAPSED)

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                hostHeightDp = maxHeight
                NewPipeSlidingPlayerHost(
                    state = state,
                    videoTitle = "Sample Video.mp4",
                    isPlaying = true,
                    positionMs = 15_000L,
                    durationMs = 60_000L,
                    onTogglePlay = { togglePlayClicks++ },
                    onDismiss = {},
                    onExpand = { expandClicks++ },
                    isBottomNavVisible = true,
                    bottomNavHeightDp = 56.dp,
                    miniThumbnailContent = {
                        Box(modifier = Modifier.fillMaxSize().testTag("mini_thumb")) {
                            BasicText("THUMB")
                        }
                    },
                    baseContent = {
                        Box(modifier = Modifier.fillMaxSize()) {
                            // Top browse feed button
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    .height(200.dp)
                                    .testTag("top_feed")
                                    .clickable { topFeedClicks++ }
                            )
                            // Bottom 56dp navigation ribbon
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .testTag("bottom_ribbon")
                                    .clickable { bottomRibbonClicks++ }
                            ) {
                                BasicText("RIBBON")
                            }
                        }
                    },
                    playerContent = {
                        // Overflowing full-screen clickable shield inside playerContent (mirrors PlayerScreen)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("player_overlay")
                                .clickable { playerContentClicks++ }
                        )
                    }
                )
            }
        }

        // 1. Miniplayer title & thumbnail must be visibly displayed (not clipped away!)
        val titleNode = composeRule.onNodeWithText("Sample Video.mp4")
        titleNode.assertIsDisplayed()
        composeRule.onNodeWithText("THUMB").assertIsDisplayed()

        // 2. Miniplayer bounds must sit directly above navBar + 56dp bottom ribbon with full 64dp height
        val expectedTop = hostHeightDp - navBarBottomDp - 56.dp - 64.dp
        val thumbBounds = composeRule.onNodeWithTag("mini_thumb").getUnclippedBoundsInRoot()
        assertEquals(expectedTop.value, thumbBounds.top.value, 1f)
        assertEquals((expectedTop + 64.dp).value, thumbBounds.bottom.value, 1f)

        // 3. Bottom 56dp ribbon MUST receive clicks without being intercepted by overflowing playerContent
        composeRule.onNodeWithTag("bottom_ribbon").performClick()
        assertEquals(
            "Bottom ribbon click should reach Layer 0 (playerContentClicks=$playerContentClicks, thumbBounds=$thumbBounds, hostHeight=$hostHeightDp)",
            1,
            bottomRibbonClicks
        )

        // 4. Top browse feed MUST receive clicks without interference
        composeRule.onNodeWithTag("top_feed").performClick()
        assertEquals("Top feed click should reach Layer 0", 1, topFeedClicks)

        // 5. Neither Layer 0 click should have hit playerContent
        assertEquals("Overflowing playerContent must not intercept Layer 0 touches", 0, playerContentClicks)

        // 6. Tapping the miniplayer bar expands it
        titleNode.performClick()
        assertEquals("Tapping miniplayer should trigger expand", 1, expandClicks)
    }

    @Test
    fun collapsedMiniplayer_docksAtBottomWhenRibbonHidden() {
        var navBarBottomDp = 0.dp
        var hostHeightDp = 0.dp

        composeRule.setContent {
            val density = LocalDensity.current
            navBarBottomDp = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
            val state = rememberSlidingPlayerState(initialStage = SlidingPlayerStage.COLLAPSED)

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                hostHeightDp = maxHeight
                NewPipeSlidingPlayerHost(
                    state = state,
                    videoTitle = "No Ribbon Video.mp4",
                    isPlaying = false,
                    positionMs = 0L,
                    durationMs = 10_000L,
                    onTogglePlay = {},
                    onDismiss = {},
                    isBottomNavVisible = false,
                    bottomNavHeightDp = 56.dp,
                    miniThumbnailContent = {
                        Box(modifier = Modifier.fillMaxSize().testTag("mini_thumb")) {
                            BasicText("THUMB")
                        }
                    },
                    baseContent = { Box(modifier = Modifier.fillMaxSize()) },
                    playerContent = { Box(modifier = Modifier.fillMaxSize()) }
                )
            }
        }

        val titleNode = composeRule.onNodeWithText("No Ribbon Video.mp4")
        titleNode.assertIsDisplayed()
        composeRule.onNodeWithText("THUMB").assertIsDisplayed()

        // Directly above navBar: [hostHeight - navBar - 64dp .. hostHeight - navBar]
        val expectedTop = hostHeightDp - navBarBottomDp - 64.dp
        val thumbBounds = composeRule.onNodeWithTag("mini_thumb").getUnclippedBoundsInRoot()
        assertEquals(expectedTop.value, thumbBounds.top.value, 1f)
        assertEquals((expectedTop + 64.dp).value, thumbBounds.bottom.value, 1f)
    }
}
