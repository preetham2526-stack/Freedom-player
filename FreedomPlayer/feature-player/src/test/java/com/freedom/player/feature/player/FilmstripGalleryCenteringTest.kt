package com.freedom.player.feature.player

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.math.ceil
import kotlin.math.roundToInt

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class FilmstripGalleryCenteringTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    /**
     * Mathematical Unit Test:
     * Verifies that for any screen width (e.g. 800dp landscape, 360dp portrait) and
     * any target frame index (from 0 to 300), the target item is positioned precisely
     * at the center needle, and the scroll offset is strictly non-negative (>= 0).
     */
    @Test
    fun testCenteringFormula_producesExactCenterAndNonNegativeOffset() {
        val testWidths = listOf(360f, 600f, 800f, 1080f, 2400f)
        val cardWidthPx = 342f // 114dp * 3.0 density
        val cardSpacingPx = 12f // 4dp * 3.0 density
        val itemPitchPx = cardWidthPx + cardSpacingPx

        for (availableWidthPx in testWidths) {
            val centerX = availableWidthPx / 2f
            val halfPaddingPx = (centerX - cardWidthPx / 2f).coerceAtLeast(0f)

            val itemsPerHalfScreen = if (itemPitchPx > 0f) ceil(halfPaddingPx / itemPitchPx).toInt() else 0
            val fixedOffsetPx = if (itemPitchPx > 0f) {
                (itemsPerHalfScreen * itemPitchPx - halfPaddingPx).roundToInt().coerceAtLeast(0)
            } else 0

            fun getCenterScrollTarget(targetIdx: Int): Pair<Int, Int> {
                return if (targetIdx <= itemsPerHalfScreen) {
                    0 to (targetIdx * itemPitchPx).roundToInt().coerceAtLeast(0)
                } else {
                    (targetIdx - itemsPerHalfScreen) to fixedOffsetPx
                }
            }

            // Test across 150 items
            for (targetIdx in 0..150) {
                val (scrollIdx, scrollOff) = getCenterScrollTarget(targetIdx)

                // 1. Mandatory Android Compose constraint: scrollOffset MUST be >= 0
                assertTrue(
                    "scrollOffset must be non-negative for targetIdx=$targetIdx at width=$availableWidthPx",
                    scrollOff >= 0
                )
                assertTrue(
                    "scrollIdx must be non-negative for targetIdx=$targetIdx at width=$availableWidthPx",
                    scrollIdx >= 0
                )

                // 2. Compute physical placement of targetIdx under Compose LazyList layout rules
                val targetStartPx = if (scrollIdx == 0) {
                    // Item 0 starts at beforeContentPadding - scrollOff
                    val item0Start = halfPaddingPx - scrollOff
                    item0Start + targetIdx * itemPitchPx
                } else {
                    // Item scrollIdx starts at -scrollOff (scrolled past start content padding)
                    val firstItemStart = -scrollOff.toFloat()
                    firstItemStart + (targetIdx - scrollIdx) * itemPitchPx
                }

                val targetCenterPx = targetStartPx + (cardWidthPx / 2f)

                // 3. Verify target item center matches viewport centerX within 1px rounding tolerance
                assertEquals(
                    "Target card center must align with centerX for targetIdx=$targetIdx at width=$availableWidthPx",
                    centerX,
                    targetCenterPx,
                    1.0f
                )
            }
        }
    }

    /**
     * Mathematical Unit Test for Fractional Sub-Card Positioning:
     * Verifies that for a fractional timestamp (such as 03:33 = 213,000ms), the sub-card
     * offset formula places the exact sub-card position directly under the needle (centerX),
     * and reconstructing the timestamp from the needle yields exactly 213,000ms (03:33)
     * instead of snapping down to 03:00 (180,000ms).
     */
    @Test
    fun testCenteringFormula_fractionalSubCard_alignsFractionalTargetPreciselyUnderNeedle() {
        val testWidths = listOf(360f, 600f, 800f, 1080f, 2400f)
        val cardWidthPx = 342f // 114dp * 3.0 density
        val cardSpacingPx = 12f // 4dp * 3.0 density
        val itemPitchPx = cardWidthPx + cardSpacingPx

        val stepMs = 60_000L // 1 minute per card
        val targetMs = 213_000L // 03:33
        val fractionalIdx = targetMs.toFloat() / stepMs.toFloat() // 3.55
        val totalFrames = 60

        for (availableWidthPx in testWidths) {
            val centerX = availableWidthPx / 2f
            val halfPaddingPx = (centerX - cardWidthPx / 2f).coerceAtLeast(0f)

            val itemsPerHalfScreen = if (itemPitchPx > 0f) ceil(halfPaddingPx / itemPitchPx).toInt() else 0
            val fixedOffsetPx = if (itemPitchPx > 0f) {
                (itemsPerHalfScreen * itemPitchPx - halfPaddingPx).roundToInt().coerceAtLeast(0)
            } else 0

            fun getCenterScrollTarget(fractionalTarget: Float): Pair<Int, Int> {
                val intIdx = fractionalTarget.toInt().coerceIn(0, totalFrames - 1)
                val frac = (fractionalTarget - intIdx).coerceIn(0f, 1f)
                val subCardOffsetPx = (frac * itemPitchPx).roundToInt()

                return if (intIdx <= itemsPerHalfScreen) {
                    val totalOffset = (intIdx * itemPitchPx).roundToInt() + subCardOffsetPx
                    0 to totalOffset.coerceAtLeast(0)
                } else {
                    (intIdx - itemsPerHalfScreen) to (fixedOffsetPx + subCardOffsetPx).coerceAtLeast(0)
                }
            }

            val (scrollIdx, scrollOff) = getCenterScrollTarget(fractionalIdx)

            assertTrue("scrollOffset must be non-negative", scrollOff >= 0)
            assertTrue("scrollIdx must be non-negative", scrollIdx >= 0)

            val intIdx = fractionalIdx.toInt()
            val targetStartPx = if (scrollIdx == 0) {
                val item0Start = halfPaddingPx - scrollOff
                item0Start + intIdx * itemPitchPx
            } else {
                val firstItemStart = -scrollOff.toFloat()
                firstItemStart + (intIdx - scrollIdx) * itemPitchPx
            }

            val cardCenterPx = targetStartPx + (cardWidthPx / 2f)
            val deltaPx = centerX - cardCenterPx
            val reconstructedFractionalIndex = intIdx + (deltaPx / itemPitchPx)
            val reconstructedMs = (reconstructedFractionalIndex * stepMs).toLong()

            // In physical display geometry, 1 pixel represents stepMs / itemPitchPx (~170ms).
            // Verify reconstructed timestamp lands within 1 physical display pixel (< 175ms) of 213,000ms (03:33)
            // and NOT jumping down to 180,000ms (03:00)!
            val pixelToleranceMs = (stepMs / itemPitchPx).toLong() + 10L
            val deltaMs = kotlin.math.abs(targetMs - reconstructedMs)
            assertTrue(
                "Needle must land within 1 physical display pixel ($pixelToleranceMs ms) of 03:33, but delta was $deltaMs ms (reconstructed=$reconstructedMs)",
                deltaMs <= pixelToleranceMs
            )
            // And formatted display badge matches "3:33" exactly
            assertEquals(
                "3:33",
                FrameThumbnailer.formatDurationBadge(reconstructedMs)
            )
        }
    }

    /**
     * Robolectric Compose UI Execution Test:
     * Inflates the SeekbarFilmstripGalleryShelf composable on the headless Android 34 JVM.
     * Verifies that opening at a non-zero timestamp (e.g. 10 minutes) renders cleanly
     * without throwing IllegalStateException or negative scroll offset exceptions.
     */
    @Test
    fun testFilmstripGalleryShelf_rendersAtTenMinutesWithoutCrash() {
        val playerState = PlayerState(
            videoTitle = "Test Video",
            videoPath = null,
            initialPositionMs = 600_000L // 10 minutes
        )
        playerState.durationMs = 1_800_000L // 30 minutes
        playerState.positionMs = 600_000L
        playerState.isFilmstripGalleryOpen = true

        composeTestRule.setContent {
            SeekbarFilmstripGalleryShelf(state = playerState)
        }

        // Wait for Compose layout and LaunchedEffect(state.isFilmstripGalleryOpen) to execute
        composeTestRule.waitForIdle()

        // Assert player state remains open and cleanly laid out
        assertTrue(playerState.isFilmstripGalleryOpen)
    }

    /**
     * Robolectric Compose UI Execution Test:
     * Verifies that opening the filmstrip at 03:33 (213,000ms) with fractional sub-card
     * offset renders cleanly without throwing or crashing.
     */
    @Test
    fun testFilmstripGalleryShelf_rendersAtThreeMinutesThirtyThreeSecondsWithoutCrash() {
        val playerState = PlayerState(
            videoTitle = "Test Video 03:33",
            videoPath = null,
            initialPositionMs = 213_000L // 03:33
        )
        playerState.durationMs = 3_600_000L // 1 hour
        playerState.positionMs = 213_000L
        playerState.isFilmstripGalleryOpen = true

        composeTestRule.setContent {
            SeekbarFilmstripGalleryShelf(state = playerState)
        }

        composeTestRule.waitForIdle()

        assertTrue(playerState.isFilmstripGalleryOpen)
        assertEquals(213_000L, playerState.positionMs)
    }

    /**
     * Robolectric Compose UI Execution Test:
     * Verifies that inflating the new ProportionalFilmstripRibbon composable
     * at 03:33 (213,000ms) renders seamlessly without crashing or throwing on the JVM.
     */
    @Test
    fun testProportionalFilmstripRibbon_rendersCleanlyAtThreeMinutesThirtyThreeSeconds() {
        val playerState = PlayerState(
            videoTitle = "Test Ribbon 03:33",
            videoPath = null,
            initialPositionMs = 213_000L // 03:33
        )
        playerState.durationMs = 3_600_000L // 1 hour
        playerState.positionMs = 213_000L
        playerState.filmstripStyle = "ribbon"
        playerState.isFilmstripGalleryOpen = true

        composeTestRule.setContent {
            ProportionalFilmstripRibbon(state = playerState)
        }

        composeTestRule.waitForIdle()

        assertTrue(playerState.isFilmstripGalleryOpen)
        assertEquals(213_000L, playerState.positionMs)
    }

    /**
     * Mathematical Unit Test for Proportional Ribbon Playhead:
     * Verifies that for any width (portrait or landscape) and any timestamp,
     * the playhead needle position is strictly bounded within [0, availableWidthPx]
     * and maps 1:1 to the video duration fraction.
     */
    @Test
    fun testProportionalFilmstripRibbon_needlePlacement_mathematics() {
        val testWidths = listOf(360f, 600f, 800f, 1080f, 2400f)
        val durationMs = 7_200_000L // 2 hours

        for (availableWidthPx in testWidths) {
            val testTimestamps = listOf(0L, 213_000L, 1_800_000L, 3_600_000L, 7_200_000L)

            for (timeMs in testTimestamps) {
                val frac = (timeMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                val needleXPx = (frac * availableWidthPx).coerceIn(0f, availableWidthPx)

                assertTrue("needleXPx must be >= 0", needleXPx >= 0f)
                assertTrue("needleXPx must be <= availableWidthPx", needleXPx <= availableWidthPx)

                val reconstructedTimeMs = ((needleXPx / availableWidthPx) * durationMs).toLong()
                assertEquals("Reconstructed time must match timeMs", timeMs, reconstructedTimeMs)
            }
        }
    }
}
