package com.freedom.player.core.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

/**
 * Cinema Capsule Scrubber dedicated exclusively to Portrait State 1.
 * Completely decoupled from Landscape [FreedomProgressBar] styles, thickness,
 * and Studio color overrides, with 0dp double horizontal inset so track ends
 * align 1:1 with timestamps, chapter pill, and glass transport controls.
 */
@Composable
fun PortraitCapsuleScrubber(
    progress: Float,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onTapSeek: ((Float) -> Unit)? = null,
    onSeekStarted: (() -> Unit)? = null,
    onSeekEnded: ((Float) -> Unit)? = null,
    onFineScrubHaptic: (() -> Unit)? = null,
    chapterBoundaries: List<Float> = emptyList(),
    bookmarkFractions: List<Float> = emptyList(),
    activeColor: Color = Color.White,
    inactiveColor: Color = Color.White.copy(alpha = 0.22f),
    pinColor: Color = Color(0xFFFFCA28),
    gap: Dp = 2.5.dp,
    tapToSeek: Boolean = true,
    enableFineScrubbing: Boolean = true,
    scrubbingEngine: String = "youtube",
    mpvSeekPrecision: String = "fast",
    interactive: Boolean = true,
    barContainerHeight: Dp = 28.dp,
    thumbnailPreview: (@Composable BoxScope.(fraction: Float, thumbXPx: Float, containerWidthPx: Float) -> Unit)? = null,
    onPullUpFilmstrip: (() -> Unit)? = null
) {
    var widthPx by remember { mutableStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableStateOf(0f) }
    var isFineScrubbing by remember { mutableStateOf(false) }
    var scrubSpeedMultiplier by remember { mutableStateOf(1f) }
    var fingerX by remember { mutableStateOf(0f) }
    var fingerY by remember { mutableStateOf(0f) }

    val density = LocalDensity.current
    val gapPx = with(density) { gap.toPx() }
    val currentProgress = (if (isDragging) dragFraction else progress).coerceIn(0f, 1f)

    val trackHeightDp by animateDpAsState(
        targetValue = if (isDragging) 5.dp else 3.5.dp,
        animationSpec = tween(durationMillis = 150),
        label = "portraitTrackHeight"
    )
    val thumbBloom by animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = tween(durationMillis = 150),
        label = "portraitThumbBloom"
    )

    val pointerModifier = if (interactive) {
        Modifier.pointerInput(
            tapToSeek,
            enableFineScrubbing,
            scrubbingEngine,
            mpvSeekPrecision,
            barContainerHeight,
            onPullUpFilmstrip
        ) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                down.consume()
                val pointerId = down.id
                val startX = down.position.x
                var lastLiveSeekAt = System.currentTimeMillis()
                var hasDragged = false
                var seekActive = false

                val trackCenterYPx = barContainerHeight.toPx() / 2f
                val usableWidth = widthPx.coerceAtLeast(1f)
                val initialFrac = if (usableWidth > 1f) {
                    (down.position.x / usableWidth).coerceIn(0f, 1f)
                } else progress

                dragFraction = initialFrac
                fingerX = down.position.x
                fingerY = down.position.y

                if (tapToSeek) {
                    isDragging = true
                    seekActive = true
                    onSeekStarted?.invoke()
                    onSeek(dragFraction)
                } else {
                    dragFraction = progress.coerceIn(0f, 1f)
                }
                isFineScrubbing = false
                scrubSpeedMultiplier = 1f

                var currentOffset = down.position

                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == pointerId } ?: break

                    if (change.changedToUpIgnoreConsumed()) {
                        change.consume()
                        val wasSeeking = seekActive
                        isDragging = false
                        isFineScrubbing = false
                        if (!hasDragged && tapToSeek && onTapSeek != null) {
                            onTapSeek(dragFraction)
                        }
                        if (wasSeeking) {
                            onSeekEnded?.invoke(dragFraction)
                        }
                        break
                    }

                    if (change.isConsumed) {
                        val wasSeeking = seekActive
                        isDragging = false
                        isFineScrubbing = false
                        if (wasSeeking) {
                            onSeekEnded?.invoke(dragFraction)
                        }
                        break
                    }

                    change.consume()
                    val movedEnough = abs(change.position.x - startX) > viewConfiguration.touchSlop
                    if (!hasDragged && movedEnough) {
                        hasDragged = true
                        if (!seekActive) {
                            isDragging = true
                            seekActive = true
                            onSeekStarted?.invoke()
                        }
                    }

                    if (hasDragged && usableWidth > 1f) {
                        fingerX = change.position.x
                        fingerY = change.position.y

                        val pullUpPx = (trackCenterYPx - change.position.y).coerceAtLeast(0f)
                        val pullUpDp = pullUpPx / density.density

                        if (onPullUpFilmstrip != null && pullUpDp > 48f) {
                            isDragging = false
                            isFineScrubbing = false
                            onPullUpFilmstrip.invoke()
                            break
                        }

                        val isMpvMode = scrubbingEngine.equals("mpv", ignoreCase = true)
                        val speedFactor = if (enableFineScrubbing && !isMpvMode) {
                            when {
                                pullUpDp > 85f -> 0.10f
                                pullUpDp > 60f -> 0.25f
                                pullUpDp > 38f -> 0.50f
                                else -> 1.0f
                            }
                        } else {
                            1.0f
                        }

                        val newlyFine = speedFactor < 1.0f
                        if (newlyFine && !isFineScrubbing) {
                            onFineScrubHaptic?.invoke()
                        }
                        isFineScrubbing = newlyFine
                        scrubSpeedMultiplier = speedFactor

                        val deltaX = change.position.x - currentOffset.x
                        val deltaFrac = (deltaX / usableWidth) * speedFactor
                        dragFraction = (dragFraction + deltaFrac).coerceIn(0f, 1f)

                        val now = System.currentTimeMillis()
                        val throttleIntervalMs = if (isMpvMode && mpvSeekPrecision.equals("fast", ignoreCase = true)) 30L else 60L
                        if (now - lastLiveSeekAt >= throttleIntervalMs) {
                            lastLiveSeekAt = now
                            onSeek(dragFraction)
                        }
                    }
                    currentOffset = change.position
                }
            }
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(barContainerHeight)
            .then(pointerModifier)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            widthPx = size.width
            val y = size.height / 2f
            val trackHeightPx = with(density) { trackHeightDp.toPx() }
            val cornerRadius = CornerRadius(trackHeightPx / 2f, trackHeightPx / 2f)

            // 0dp internal inset -> 100% flush width alignment with timestamps & glass transport deck
            val layout = SeekbarTrackGeometry.compute(
                widthPx = size.width,
                currentProgress = currentProgress,
                chapterBoundaries = chapterBoundaries,
                bookmarkFractions = bookmarkFractions,
                gapPx = gapPx,
                trackInsetPx = 0f
            )

            val trackTop = y - trackHeightPx / 2f
            val fillColor = if (isDragging && isFineScrubbing) Color(0xFF64FFDA) else activeColor

            // 1. Segmented capsule track with clean 2.5dp chapter splits
            layout.segments.forEach { seg ->
                if (seg.width > 0f) {
                    drawRoundRect(
                        color = inactiveColor,
                        topLeft = Offset(seg.startX, trackTop),
                        size = Size(seg.width, trackHeightPx),
                        cornerRadius = cornerRadius
                    )
                }
                if (seg.fillWidth > 0f) {
                    drawRoundRect(
                        color = fillColor,
                        topLeft = Offset(seg.startX, trackTop),
                        size = Size(seg.fillWidth, trackHeightPx),
                        cornerRadius = cornerRadius
                    )
                }
            }

            // 2. Bookmarks flush inside capsule track
            val pinW = with(density) { 3.dp.toPx() }
            val pinCorner = CornerRadius(with(density) { 1.5.dp.toPx() })
            layout.bookmarkXs.forEach { bx ->
                val pinLeft = (bx - pinW / 2f).coerceIn(0f, (size.width - pinW).coerceAtLeast(0f))
                drawRoundRect(
                    color = pinColor,
                    topLeft = Offset(pinLeft, trackTop),
                    size = Size(pinW, trackHeightPx),
                    cornerRadius = pinCorner
                )
            }

            // 3. Thumb clamped inside [radius, width - radius] so it never clips or forces side inset
            val restThumbR = with(density) { if (interactive) 5.dp.toPx() else 4.dp.toPx() }
            val dragThumbR = with(density) { 7.dp.toPx() }
            val currentThumbR = restThumbR + (dragThumbR - restThumbR) * thumbBloom
            val clampedThumbX = layout.thumbX.coerceIn(
                currentThumbR,
                (size.width - currentThumbR).coerceAtLeast(currentThumbR)
            )

            if (isDragging && interactive) {
                val haloColor = if (isFineScrubbing) Color(0xFF64FFDA).copy(alpha = 0.35f) else activeColor.copy(alpha = 0.22f)
                val haloRadius = with(density) { (if (isFineScrubbing) 14.dp else 12.dp).toPx() } * thumbBloom
                val clampedHaloX = layout.thumbX.coerceIn(
                    haloRadius,
                    (size.width - haloRadius).coerceAtLeast(haloRadius)
                )
                drawCircle(
                    color = haloColor,
                    radius = haloRadius,
                    center = Offset(clampedHaloX, y)
                )
            }

            drawCircle(
                color = fillColor,
                radius = currentThumbR,
                center = Offset(clampedThumbX, y)
            )

            // 4. Fine-scrub guide line to finger
            if (interactive && isDragging && isFineScrubbing && fingerY < y) {
                drawLine(
                    color = Color(0xFF64FFDA).copy(alpha = 0.5f),
                    start = Offset(clampedThumbX, y - currentThumbR),
                    end = Offset(fingerX.coerceIn(0f, size.width), fingerY),
                    strokeWidth = 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                )
                drawCircle(
                    color = Color(0xFF64FFDA).copy(alpha = 0.8f),
                    radius = with(density) { 4.dp.toPx() },
                    center = Offset(fingerX.coerceIn(0f, size.width), fingerY)
                )
            }
        }

        // 5. Floating 16:9 Thumbnail Preview
        if (interactive && isDragging && thumbnailPreview != null) {
            val thumbXPx = dragFraction * widthPx.coerceAtLeast(1f)
            thumbnailPreview(dragFraction, thumbXPx, widthPx)
        }

        // 6. Floating Fine Scrubbing Pill Badge
        if (interactive && isDragging && isFineScrubbing) {
            val fineBadgeOffsetY = if (thumbnailPreview != null) (-118).dp else (-28).dp
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = fineBadgeOffsetY)
                    .background(Color(0xEE121820), RoundedCornerShape(10.dp))
                    .border(1.dp, Color(0xFF64FFDA).copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(modifier = Modifier.size(5.dp).background(Color(0xFF64FFDA), CircleShape))
                    BasicText(
                        text = when {
                            scrubSpeedMultiplier <= 0.15f -> "Super Fine (0.1x)"
                            scrubSpeedMultiplier <= 0.35f -> "Fine (0.25x)"
                            else -> "Half (0.5x)"
                        },
                        style = TextStyle(color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }
}
