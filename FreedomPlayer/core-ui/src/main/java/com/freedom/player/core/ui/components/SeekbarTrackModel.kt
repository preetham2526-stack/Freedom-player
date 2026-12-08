package com.freedom.player.core.ui.components

import androidx.compose.runtime.Immutable

/**
 * Immutable representation of a single timeline track segment (e.g. between two chapters).
 */
@Immutable
data class SeekbarSegment(
    val index: Int,
    val startFraction: Float,
    val endFraction: Float,
    val startX: Float,
    val endX: Float,
    val fillEndX: Float
) {
    val width: Float get() = (endX - startX).coerceAtLeast(0f)
    val fillWidth: Float get() = (fillEndX - startX).coerceAtLeast(0f)
    val isPartiallyFilled: Boolean get() = fillEndX > startX && fillEndX < endX
    val isFullyFilled: Boolean get() = fillEndX >= endX
}

/**
 * Single source of truth containing all pre-computed geometry for seekbar rendering across all styles.
 */
@Immutable
data class SeekbarLayoutModel(
    val drawableWidth: Float,
    val segments: List<SeekbarSegment>,
    val chapterNotchXs: List<Float>,
    val bookmarkXs: List<Float>,
    val thumbX: Float
)

/**
 * Pure mathematical geometry calculator for timeline segments.
 * Eliminates duplicate calculations across all 7 seekbar styles.
 */
object SeekbarTrackGeometry {

    /**
     * Track inset is 0dp across all styles: the track spans [0..widthPx] edge-to-edge
     * with zero dead margin, while thumbs/handles stay flush inside the track via [computeFlushThumbCenterX].
     */
    @Suppress("UNUSED_PARAMETER")
    fun resolveStyleTrackInsetDp(style: String, thicknessMode: String): Float = 0f

    /**
     * Maps a normalized [0f..1f] progress fraction to a flush-edge thumb center X
     * within [halfThumbPx, widthPx - halfThumbPx], ensuring the thumb's outer edge
     * never crosses past the ends of the [0f..widthPx] horizontal track line.
     */
    fun computeFlushThumbCenterX(
        widthPx: Float,
        progress: Float,
        halfThumbPx: Float
    ): Float {
        if (widthPx <= 0f) return 0f
        val clampedHalf = halfThumbPx.coerceIn(0f, widthPx / 2f)
        val travel = (widthPx - 2f * clampedHalf).coerceAtLeast(0f)
        return clampedHalf + progress.coerceIn(0f, 1f) * travel
    }

    fun compute(
        widthPx: Float,
        currentProgress: Float,
        chapterBoundaries: List<Float>,
        bookmarkFractions: List<Float>,
        gapPx: Float,
        trackInsetPx: Float = 0f
    ): SeekbarLayoutModel {
        if (widthPx <= 0f) {
            return SeekbarLayoutModel(
                drawableWidth = 0f,
                segments = emptyList(),
                chapterNotchXs = emptyList(),
                bookmarkXs = emptyList(),
                thumbX = 0f
            )
        }

        val clampedProgress = currentProgress.coerceIn(0f, 1f)
        val usableWidth = (widthPx - 2f * trackInsetPx).coerceAtLeast(0f)
        val thumbX = trackInsetPx + clampedProgress * usableWidth

        val boundaries = if (chapterBoundaries.isNotEmpty()) {
            (listOf(0f) + chapterBoundaries.filter { it in 0f..1f } + listOf(1f)).distinct().sorted()
        } else {
            listOf(0f, 1f)
        }

        val segmentCount = (boundaries.size - 1).coerceAtLeast(1)

        val segments = ArrayList<SeekbarSegment>(segmentCount)
        val chapterNotchXs = ArrayList<Float>()

        if (boundaries.size > 2) {
            val totalGap = gapPx * (segmentCount - 1).coerceAtLeast(0)
            val drawableWidth = (usableWidth - totalGap).coerceAtLeast(0f)

            var xCursor = trackInsetPx
            for (i in 0 until segmentCount) {
                val segStart = boundaries[i]
                val segEnd = boundaries[i + 1]
                val segWidth = (segEnd - segStart) * drawableWidth
                val segStartX = xCursor
                val segEndX = xCursor + segWidth

                val fillEndX = when {
                    clampedProgress <= segStart -> segStartX
                    clampedProgress >= segEnd -> segEndX
                    else -> segStartX + ((clampedProgress - segStart) / (segEnd - segStart)) * segWidth
                }

                segments.add(
                    SeekbarSegment(
                        index = i,
                        startFraction = segStart,
                        endFraction = segEnd,
                        startX = segStartX,
                        endX = segEndX,
                        fillEndX = fillEndX
                    )
                )

                xCursor = segEndX + gapPx
            }

            // Chapter divider notch positions at boundary fractions (excluding 0f and 1f)
            for (i in 1 until boundaries.size - 1) {
                chapterNotchXs.add(trackInsetPx + boundaries[i] * usableWidth)
            }

            val bookmarkXs = bookmarkFractions.map { frac ->
                trackInsetPx + frac.coerceIn(0f, 1f) * usableWidth
            }

            return SeekbarLayoutModel(
                drawableWidth = drawableWidth,
                segments = segments,
                chapterNotchXs = chapterNotchXs,
                bookmarkXs = bookmarkXs,
                thumbX = thumbX
            )
        } else {
            // Unsegmented track (0 chapters)
            val fillEndX = trackInsetPx + clampedProgress * usableWidth
            segments.add(
                SeekbarSegment(
                    index = 0,
                    startFraction = 0f,
                    endFraction = 1f,
                    startX = trackInsetPx,
                    endX = trackInsetPx + usableWidth,
                    fillEndX = fillEndX
                )
            )

            val bookmarkXs = bookmarkFractions.map { frac ->
                trackInsetPx + frac.coerceIn(0f, 1f) * usableWidth
            }

            return SeekbarLayoutModel(
                drawableWidth = usableWidth,
                segments = segments,
                chapterNotchXs = emptyList(),
                bookmarkXs = bookmarkXs,
                thumbX = thumbX
            )
        }
    }
}
