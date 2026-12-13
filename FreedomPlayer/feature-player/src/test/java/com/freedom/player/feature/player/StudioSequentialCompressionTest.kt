package com.freedom.player.feature.player

import com.freedom.player.core.data.StudioBarrierMode
import com.freedom.player.core.data.StudioPillContainerMode
import com.freedom.player.core.data.StudioSpacerExpand
import com.freedom.player.core.data.StudioSpacerMode
import com.freedom.player.core.data.StudioToken
import com.freedom.player.core.data.StudioTokenType
import com.freedom.player.core.data.calculateCompartmentMinSpanDp
import com.freedom.player.core.data.clampStopperOffsetsDp
import com.freedom.player.core.data.computeSpacerEditBoundsDp
import com.freedom.player.core.data.computeStopperEditBoundsDp
import com.freedom.player.core.data.estimateTokenSpanDp
import com.freedom.player.core.data.resolveSequentialRowCompression
import com.freedom.player.core.data.resolveSpacerCorridor
import com.freedom.player.core.data.resolveSpacerWidthDp
import com.freedom.player.core.ui.components.StudioPillSizing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StudioSequentialCompressionTest {

    private fun actionToken(id: String, size: String = "L", sizeDp: Float? = null): StudioToken =
        StudioToken(
            id = id,
            type = StudioTokenType.ACTION,
            label = id,
            size = size,
            sizeDp = sizeDp
        )

    private fun fixedSpacer(id: String, dp: Float, percent: Float): StudioToken =
        StudioToken(
            id = id,
            type = StudioTokenType.SPACER,
            label = "Fixed Spacer",
            spacerMode = StudioSpacerMode.FIXED,
            spacerDp = dp,
            spacerPercent = percent
        )

    @Test
    fun `modern mxplayer controls row compresses fixed spacers when side panel squeezes width`() {
        val tokens = listOf(
            actionToken("lock", size = "L"),
            fixedSpacer("s1", dp = 214f, percent = 26.75f),
            actionToken("prev", size = "XL"),
            fixedSpacer("s2", dp = 48f, percent = 6.0f),
            actionToken("play_pause", size = "XL", sizeDp = 48f),
            fixedSpacer("s3", dp = 48f, percent = 6.0f),
            actionToken("next", size = "XL"),
            fixedSpacer("s4", dp = 146f, percent = 18.25f),
            actionToken("aspect_ratio", size = "L"),
            fixedSpacer("s5", dp = 16f, percent = 2.0f),
            actionToken("pip", size = "L")
        )

        val squeezedWidth = 420f
        val compression = resolveSequentialRowCompression(
            tokens = tokens,
            availableWidthDp = squeezedWidth,
            totalWidthDp = squeezedWidth,
            itemSpacingDp = 8f
        )

        assertTrue(
            "Expected fixed spacers to compress when squeezed to 420dp, got ${compression.fixedSpacerScale}",
            compression.fixedSpacerScale < 1.0f
        )
        assertEquals(
            "Auto gaps should remain uncompressed when fixed spacers absorb the deficit",
            1.0f,
            compression.gapScale,
            0.001f
        )

        val compressedSpacerSum = tokens
            .filter { it.type == StudioTokenType.SPACER }
            .sumOf { (resolveSpacerWidthDp(it, squeezedWidth) * compression.fixedSpacerScale).coerceAtLeast(2f).toDouble() }
            .toFloat()

        assertTrue(
            "Compressed spacers ($compressedSpacerSum) + buttons must fit within $squeezedWidth",
            compressedSpacerSum < squeezedWidth * 0.50f
        )
    }

    @Test
    fun `row with small fixed spacers does not compress when it already fits`() {
        val tokens = listOf(
            actionToken("lock", size = "L"),
            fixedSpacer("s1", dp = 20f, percent = 2.5f),
            actionToken("play_pause", size = "XL", sizeDp = 48f),
            fixedSpacer("s2", dp = 6f, percent = 0.75f),
            actionToken("pip", size = "L")
        )

        val compression = resolveSequentialRowCompression(
            tokens = tokens,
            availableWidthDp = 420f,
            totalWidthDp = 420f,
            itemSpacingDp = 8f
        )

        assertEquals(1.0f, compression.fixedSpacerScale, 0.0001f)
        assertEquals(1.0f, compression.gapScale, 0.0001f)
    }

    @Test
    fun `gapScale collapses when fixed spacers alone cannot absorb deficit`() {
        val tokens = listOf(
            actionToken("a1"),
            actionToken("a2"),
            actionToken("a3"),
            actionToken("a4"),
            actionToken("a5"),
            fixedSpacer("s1", dp = 20f, percent = 5f),
            actionToken("a6")
        )

        val compression = resolveSequentialRowCompression(
            tokens = tokens,
            availableWidthDp = 240f,
            totalWidthDp = 240f,
            itemSpacingDp = 8f
        )

        assertTrue(compression.fixedSpacerScale < 1.0f)
        assertTrue(compression.gapScale < 1.0f)
    }

    @Test
    fun `frameless master style hides pills for default inherit tokens including furniture`() {
        val inheritAction = StudioToken(id = "play_pause", type = StudioTokenType.ACTION, label = "Play")
        val inheritTitle = StudioToken(id = "video_title", type = StudioTokenType.FURNITURE, label = "Video Title")
        val inheritTime = StudioToken(id = "time_elapsed", type = StudioTokenType.FURNITURE, label = "Time")
        val customIsland = StudioToken(
            id = "quick_actions",
            type = StudioTokenType.ACTION,
            label = "Quick",
            pillContainerMode = StudioPillContainerMode.CUSTOM
        )

        assertFalse(StudioPillSizing.isTokenPillVisible(inheritAction, isMasterGlass = false))
        assertFalse(StudioPillSizing.isTokenPillVisible(inheritTitle, isMasterGlass = false))
        assertFalse(StudioPillSizing.isTokenPillVisible(inheritTime, isMasterGlass = false))
        assertTrue(StudioPillSizing.isTokenPillVisible(customIsland, isMasterGlass = false))
        assertTrue(StudioPillSizing.isTokenPillVisible(inheritAction, isMasterGlass = true))
    }

    @Test
    fun `estimateTokenSpanDp respects frameless master style and container mode`() {
        val action = StudioToken(id = "back", type = StudioTokenType.ACTION, label = "Back", size = "M")
        val forcedFrameless = action.copy(pillContainerMode = StudioPillContainerMode.FRAMELESS)
        val forcedCustom = action.copy(pillContainerMode = StudioPillContainerMode.CUSTOM)

        assertEquals(36f, estimateTokenSpanDp(action, isVertical = false, isMasterGlass = true), 0.01f)
        assertEquals(32f, estimateTokenSpanDp(action, isVertical = false, isMasterGlass = false), 0.01f)
        assertEquals(32f, estimateTokenSpanDp(forcedFrameless, isVertical = false, isMasterGlass = true), 0.01f)
        assertEquals(36f, estimateTokenSpanDp(forcedCustom, isVertical = false, isMasterGlass = false), 0.01f)
    }

    @Test
    fun `clampStopperOffsetsDp and computeStopperEditBoundsDp lock stoppers without crushing icons`() {
        val left1 = actionToken("back", size = "M")
        val left2 = actionToken("lock", size = "M")
        val stopper1 = StudioToken(
            id = "s1",
            type = StudioTokenType.STOPPER,
            label = "Stopper 1",
            barrierMode = StudioBarrierMode.DP_LEFT,
            barrierValue = 10f // Try to push all the way to left edge
        )
        val mid1 = actionToken("play_pause", size = "M")
        val stopper2 = StudioToken(
            id = "s2",
            type = StudioTokenType.STOPPER,
            label = "Stopper 2",
            barrierMode = StudioBarrierMode.DP_LEFT,
            barrierValue = 715f // Try to push past right edge on 720dp safe canvas
        )
        val right1 = actionToken("subtitles", size = "M")
        val tokens = listOf(left1, left2, stopper1, mid1, stopper2, right1)
        val safeSpan = 720f

        val minLeft = calculateCompartmentMinSpanDp(listOf(left1, left2), itemSpacingDp = 8f, isMasterGlass = false)
        val minMid = calculateCompartmentMinSpanDp(listOf(mid1), itemSpacingDp = 8f, isMasterGlass = false)
        val minRight = calculateCompartmentMinSpanDp(listOf(right1), itemSpacingDp = 8f, isMasterGlass = false)

        val clamped = clampStopperOffsetsDp(
            stoppers = listOf(stopper1, stopper2),
            sectionTokens = tokens,
            totalSpanDp = safeSpan,
            itemSpacingDp = 8f,
            isMasterGlass = false
        )

        assertEquals(minLeft, clamped[0], 0.01f)
        assertEquals(safeSpan - minRight, clamped[1], 0.01f)
        assertTrue(clamped[1] - clamped[0] >= minMid)

        val (s1Min, s1Max) = computeStopperEditBoundsDp(
            targetStopperId = "s1",
            sectionTokens = tokens,
            totalSpanDp = safeSpan,
            itemSpacingDp = 8f,
            isMasterGlass = false
        )
        assertEquals(minLeft, s1Min, 0.01f)
        assertTrue(s1Max <= 715f - minMid + 0.01f)
    }

    @Test
    fun `pinned spacer locks growth in its expand direction without crushing other spacers`() {
        val leftIcon = actionToken("back", size = "M")
        val behindSpacer = fixedSpacer("behind", dp = 40f, percent = 5f)
        val pinnedSpacer = StudioToken(
            id = "pinned",
            type = StudioTokenType.SPACER,
            label = "Pinned Spacer",
            spacerMode = StudioSpacerMode.FIXED,
            spacerDp = 500f,
            spacerExpandDirection = StudioSpacerExpand.EXPAND_LEFT,
            isAnchorAuto = false,
            barrierMode = StudioBarrierMode.DP_LEFT,
            barrierValue = 400f
        )
        val rightIcon = actionToken("subtitles", size = "M")
        val tokens = listOf(leftIcon, behindSpacer, pinnedSpacer, rightIcon)
        val safeSpan = 720f

        val minLeft = calculateCompartmentMinSpanDp(listOf(leftIcon, behindSpacer), itemSpacingDp = 8f, isMasterGlass = false, totalSpanDp = safeSpan)
        val minRight = calculateCompartmentMinSpanDp(listOf(rightIcon), itemSpacingDp = 8f, isMasterGlass = false, totalSpanDp = safeSpan)

        val bounds = computeSpacerEditBoundsDp(
            targetSpacerId = "pinned",
            sectionTokens = tokens,
            totalSpanDp = safeSpan,
            itemSpacingDp = 8f,
            isMasterGlass = false
        )

        // Anchor at 400dp expanding left: max width is 400 - minLeft (preserving behindSpacer 40dp + leftIcon 32dp)
        assertEquals(400f - minLeft, bounds.maxWidthDp, 0.01f)

        val (corridorStart, corridorEnd) = resolveSpacerCorridor(
            token = pinnedSpacer,
            totalWidthDp = safeSpan,
            minStartDp = minLeft,
            maxEndDp = safeSpan - minRight
        )
        assertEquals(minLeft, corridorStart, 0.01f)
        assertEquals(400f, corridorEnd, 0.01f)
    }
}
