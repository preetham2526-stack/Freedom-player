package com.freedom.player.feature.player

import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import com.freedom.player.core.ui.components.FreedomProgressBar
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.TIRAMISU], qualifiers = "w800dp-h400dp-xhdpi", manifest = Config.NONE)
class FloatingThumbnailPositionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun floatingThumbnail_anchorsToTopStart_andTracksScrubWithinBounds() {
        composeRule.setContent {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                FreedomProgressBar(
                    progress = 0.0f,
                    onTapSeek = {},
                    onSeek = {},
                    thumbnailPreview = { frac, thumbX, width ->
                        FloatingSeekbarThumbnailPreview(
                            videoPath = null,
                            durationMs = 600_000L,
                            scrubFraction = frac,
                            thumbXPx = thumbX,
                            containerWidthPx = width,
                            modifier = Modifier.testTag("THUMB_PREVIEW_ROOT")
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        composeRule.waitForIdle()
        val rootWidth = composeRule.onRoot().fetchSemanticsNode().boundsInRoot.width

        // Scrub near left edge (5%): thumbnail root must be at left=0, and text must be on left half (not centered!)
        composeRule.onRoot().performTouchInput {
            down(center.copy(x = width * 0.05f, y = height - 24f))
        }
        composeRule.waitForIdle()
        val previewRootAt5 = composeRule.onNodeWithTag("THUMB_PREVIEW_ROOT").fetchSemanticsNode().boundsInRoot
        val textAt5 = composeRule.onNodeWithText("/", substring = true).fetchSemanticsNode().boundsInRoot
        assertTrue("Thumbnail root left should be 0f, was ${previewRootAt5.left}", previewRootAt5.left < 1f)
        assertTrue("Thumbnail text at 5% should be on left side (< ${rootWidth * 0.3f}), was ${textAt5.left}", textAt5.left < rootWidth * 0.3f)

        // Scrub near right edge (95%): text must stay within screen bounds (< rootWidth)
        composeRule.onRoot().performTouchInput {
            moveTo(center.copy(x = width * 0.95f, y = height - 24f))
        }
        composeRule.waitForIdle()
        val textAt95 = composeRule.onNodeWithText("/", substring = true).fetchSemanticsNode().boundsInRoot
        assertTrue("Thumbnail text at 95% should stay inside screen (< $rootWidth), was ${textAt95.right}", textAt95.right <= rootWidth)

        composeRule.onRoot().performTouchInput { up() }
    }
}
