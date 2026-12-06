package com.freedom.player.feature.player

import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.down
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.moveTo
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.up
import androidx.compose.ui.unit.dp
import com.freedom.player.core.ui.components.FreedomProgressBar
import com.freedom.player.core.ui.components.SeekbarTrackGeometry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Verifies that all seekbar styles use 0dp track inset (zero dead space),
 * [SeekbarTrackGeometry.computeFlushThumbCenterX] keeps the thumb's outer edge
 * strictly flush with [0f..widthPx], and [FreedomProgressBar] pointer scrubbing
 * maps edge-to-edge drags cleanly from 0% to 100%.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.TIRAMISU], qualifiers = "w360dp-h800dp-xhdpi", manifest = Config.NONE)
class SeekbarFlushEdgeGeometryTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `all seekbar styles resolve to 0dp track inset`() {
        val styles = listOf("youtube", "mpv-android", "mpv_android", "flow", "gradient", "minimal", "mpv", "mx")
        val thicknesses = listOf("thin", "medium", "thick", "custom_6")
        for (style in styles) {
            for (thickness in thicknesses) {
                assertEquals(
                    "Expected 0dp inset for style=$style thickness=$thickness",
                    0f,
                    SeekbarTrackGeometry.resolveStyleTrackInsetDp(style, thickness),
                    0.001f
                )
            }
        }
    }

    @Test
    fun `flush thumb outer edge stays strictly within track bounds at 0, 50, and 100 percent`() {
        val widthPx = 1000f
        val thumbRadius = 12f

        val atStart = SeekbarTrackGeometry.computeFlushThumbCenterX(widthPx, 0f, thumbRadius)
        assertEquals(thumbRadius, atStart, 0.001f)
        assertEquals(0f, atStart - thumbRadius, 0.001f)

        val atMid = SeekbarTrackGeometry.computeFlushThumbCenterX(widthPx, 0.5f, thumbRadius)
        assertEquals(500f, atMid, 0.001f)

        val atEnd = SeekbarTrackGeometry.computeFlushThumbCenterX(widthPx, 1f, thumbRadius)
        assertEquals(widthPx - thumbRadius, atEnd, 0.001f)
        assertEquals(widthPx, atEnd + thumbRadius, 0.001f)
    }

    @Test
    fun `flush thumb clamps out-of-range progress and handles narrow widths safely`() {
        assertEquals(10f, SeekbarTrackGeometry.computeFlushThumbCenterX(200f, -0.5f, 10f), 0.001f)
        assertEquals(190f, SeekbarTrackGeometry.computeFlushThumbCenterX(200f, 1.5f, 10f), 0.001f)
        assertEquals(0f, SeekbarTrackGeometry.computeFlushThumbCenterX(0f, 0.5f, 10f), 0.001f)
        assertEquals(5f, SeekbarTrackGeometry.computeFlushThumbCenterX(10f, 1f, 20f), 0.001f)
    }

    @Test
    fun `FreedomProgressBar pointer drag reaches exact 0 and 100 percent at edges`() {
        var lastEnded = -1f
        composeRule.setContent {
            Box(modifier = Modifier.width(300.dp)) {
                FreedomProgressBar(
                    progress = 0.5f,
                    style = "youtube",
                    thicknessMode = "medium",
                    onSeek = {},
                    onSeekEnded = { lastEnded = it },
                    modifier = Modifier.testTag("seekbar")
                )
            }
        }

        // Drag to far right edge -> 1.0f
        composeRule.onNodeWithTag("seekbar").performTouchInput {
            down(center)
            moveTo(Offset(right, centerY))
            up()
        }
        composeRule.waitForIdle()
        assertEquals(1.0f, lastEnded, 0.01f)

        // Drag to far left edge -> 0.0f
        composeRule.onNodeWithTag("seekbar").performTouchInput {
            down(center)
            moveTo(Offset(left, centerY))
            up()
        }
        composeRule.waitForIdle()
        assertEquals(0.0f, lastEnded, 0.01f)
    }

    @Test
    fun `mpv-android style FreedomProgressBar pointer drag reaches exact 0 and 100 percent`() {
        var lastEnded = -1f
        composeRule.setContent {
            Box(modifier = Modifier.width(300.dp)) {
                FreedomProgressBar(
                    progress = 0.5f,
                    style = "mpv-android",
                    thicknessMode = "medium",
                    onSeek = {},
                    onSeekEnded = { lastEnded = it },
                    modifier = Modifier.testTag("seekbar_mpv")
                )
            }
        }

        composeRule.onNodeWithTag("seekbar_mpv").performTouchInput {
            down(center)
            moveTo(Offset(right, centerY))
            up()
        }
        composeRule.waitForIdle()
        assertEquals(1.0f, lastEnded, 0.01f)

        composeRule.onNodeWithTag("seekbar_mpv").performTouchInput {
            down(center)
            moveTo(Offset(left, centerY))
            up()
        }
        composeRule.waitForIdle()
        assertEquals(0.0f, lastEnded, 0.01f)
    }

    @Test
    fun `new seekbar styles capsule m3_wavy infuse ruler render and scrub 0 to 100 percent`() {
        val newStyles = listOf("capsule", "capsule_groove", "m3_wavy", "infuse", "ruler")
        val activeStyle = androidx.compose.runtime.mutableStateOf(newStyles.first())
        var lastEnded = -1f
        composeRule.setContent {
            Box(modifier = Modifier.width(300.dp)) {
                FreedomProgressBar(
                    progress = 0.5f,
                    style = activeStyle.value,
                    thicknessMode = "medium",
                    chapterBoundaries = listOf(0.25f, 0.75f),
                    bookmarkFractions = listOf(0.4f),
                    onSeek = {},
                    onSeekEnded = { lastEnded = it },
                    modifier = Modifier.testTag("seekbar_new")
                )
            }
        }

        for (style in newStyles) {
            activeStyle.value = style
            lastEnded = -1f
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("seekbar_new").performTouchInput {
                down(center)
                moveTo(Offset(right, centerY))
                up()
            }
            composeRule.waitForIdle()
            assertEquals("Expected 1.0f at right edge for $style", 1.0f, lastEnded, 0.01f)

            composeRule.onNodeWithTag("seekbar_new").performTouchInput {
                down(center)
                moveTo(Offset(left, centerY))
                up()
            }
            composeRule.waitForIdle()
            assertEquals("Expected 0.0f at left edge for $style", 0.0f, lastEnded, 0.01f)
        }
    }

    @Test
    fun `withSectionNudgePercent allows unclamped travel past 0 and 100 percent`() {
        val base = com.freedom.player.core.data.StudioLayoutConfig()
        val nudgedAboveTop = base.withSectionNudgePercent(com.freedom.player.core.data.StudioZoneId.TOP_HEADER, -0.20f)
        val topSec = nudgedAboveTop.sections.first { it.id == com.freedom.player.core.data.StudioZoneId.TOP_HEADER }
        org.junit.Assert.assertTrue("Expected unclamped negative yPercent, got ${topSec.yPercent}", topSec.yPercent < 0f)
        assertEquals(0f, topSec.yOffsetDp, 0.001f)

        val nudgedBelowBottom = base.withSectionNudgePercent(com.freedom.player.core.data.StudioZoneId.BOTTOM_TRANSPORT, 0.30f)
        val btmSec = nudgedBelowBottom.sections.first { it.id == com.freedom.player.core.data.StudioZoneId.BOTTOM_TRANSPORT }
        org.junit.Assert.assertTrue("Expected unclamped >1.0 yPercent, got ${btmSec.yPercent}", btmSec.yPercent > 1f)
        assertEquals(0f, btmSec.yOffsetDp, 0.001f)
    }

    @Test
    fun `SwipeGestureHud renders all active styles and legacy aliases without error`() {
        val styles = listOf(
            com.freedom.player.core.ui.components.SwipeOverlayStyles.MORPHE_VERTICAL,
            com.freedom.player.core.ui.components.SwipeOverlayStyles.IOS_PILL,
            com.freedom.player.core.ui.components.SwipeOverlayStyles.M3_WAVY,
            com.freedom.player.core.ui.components.SwipeOverlayStyles.CIRCULAR,
            com.freedom.player.core.ui.components.SwipeOverlayStyles.VERTICAL_MONOCHROME,
            "morphe_vertical_minimal",
            "vertical_minimal"
        )
        val activeStyle = androidx.compose.runtime.mutableStateOf(styles.first())
        composeRule.setContent {
            com.freedom.player.core.ui.components.SwipeGestureHud(
                isVisible = true,
                type = com.freedom.player.core.ui.components.SwipeHudType.VOLUME,
                fraction = 0.65f,
                displayValue = "65%",
                style = activeStyle.value,
                containerMode = "studio_pill",
                pillSpec = com.freedom.player.core.ui.components.PillSpec()
            )
        }
        for (s in styles) {
            activeStyle.value = s
            composeRule.waitForIdle()
        }
    }
}
