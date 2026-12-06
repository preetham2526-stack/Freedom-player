package com.freedom.player.core.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.freedom.player.core.ui.LocalFreedomColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Clean Single-Contract Fast Scroll Adapter:
 * Decouples Compose list/grid internals from the scrollbar rendering and physics engine.
 */
@Stable
interface FastScrollAdapter {
    val progress: Float
    val isScrollable: Boolean
    val totalItems: Int
    val isScrollInProgress: Boolean
    suspend fun scrollToProgress(progress: Float)
    suspend fun scrollToItem(index: Int)
}

/**
 * LazyList adapter with continuous sub-item pixel offset precision ported from Android RecyclerView.
 */
@Composable
fun rememberLazyListScrollAdapter(listState: LazyListState): FastScrollAdapter {
    return remember(listState) {
        object : FastScrollAdapter {
            private val metrics by derivedStateOf {
                val info = listState.layoutInfo
                val total = info.totalItemsCount
                val visible = info.visibleItemsInfo
                if (total == 0 || visible.isEmpty()) {
                    Triple(0f, false, total)
                } else {
                    val first = visible.first()
                    val last = visible.last()
                    val laidOutArea = abs((last.offset + last.size) - first.offset)
                    val laidOutRange = abs(last.index - first.index) + 1
                    val avgSize = laidOutArea.toFloat() / laidOutRange.coerceAtLeast(1)
                    val scrollOffset = (first.index * avgSize) - first.offset
                    val scrollRange = total * avgSize
                    val viewportHeight = (info.viewportEndOffset - info.viewportStartOffset).toFloat()
                    val maxScroll = (scrollRange - viewportHeight).coerceAtLeast(1f)
                    val isScrollable = scrollRange > viewportHeight && total > visible.size
                    val prog = (scrollOffset / maxScroll).coerceIn(0f, 1f)
                    Triple(prog, isScrollable, total)
                }
            }

            override val progress: Float get() = metrics.first
            override val isScrollable: Boolean get() = metrics.second
            override val totalItems: Int get() = metrics.third
            override val isScrollInProgress: Boolean get() = listState.isScrollInProgress

            override suspend fun scrollToProgress(progress: Float) {
                val info = listState.layoutInfo
                val total = info.totalItemsCount
                val visible = info.visibleItemsInfo
                if (total == 0 || visible.isEmpty()) return
                val first = visible.first()
                val last = visible.last()
                val laidOutArea = abs((last.offset + last.size) - first.offset)
                val laidOutRange = abs(last.index - first.index) + 1
                val avgSize = laidOutArea.toFloat() / laidOutRange.coerceAtLeast(1)
                val scrollRange = total * avgSize
                val viewportHeight = (info.viewportEndOffset - info.viewportStartOffset).toFloat()
                val maxScroll = (scrollRange - viewportHeight).coerceAtLeast(1f)
                val targetScrollOffset = progress * maxScroll

                val targetItemIndex = (targetScrollOffset / avgSize).toInt().coerceIn(0, total - 1)
                val targetItemOffset = (targetScrollOffset - (targetItemIndex * avgSize)).roundToInt().coerceAtLeast(0)
                listState.scrollToItem(index = targetItemIndex, scrollOffset = targetItemOffset)
            }

            override suspend fun scrollToItem(index: Int) {
                listState.scrollToItem(index)
            }
        }
    }
}

/**
 * LazyGrid adapter with row-normalized distribution and sub-row pixel precision ported from Android RecyclerView.
 */
@Composable
fun rememberLazyGridScrollAdapter(gridState: LazyGridState): FastScrollAdapter {
    return remember(gridState) {
        object : FastScrollAdapter {
            private val metrics by derivedStateOf {
                val info = gridState.layoutInfo
                val visible = info.visibleItemsInfo
                val total = info.totalItemsCount
                if (total == 0 || visible.isEmpty()) {
                    Triple(0f, false, total)
                } else {
                    val firstItemY = visible.first().offset.y
                    val columns = visible.count { it.offset.y == firstItemY }.coerceAtLeast(1)
                    val totalRows = (total + columns - 1) / columns
                    val first = visible.first()
                    val last = visible.last()
                    val firstRow = first.index / columns
                    val lastRow = last.index / columns
                    val laidOutArea = abs((last.offset.y + last.size.height) - first.offset.y)
                    val laidOutRows = abs(lastRow - firstRow) + 1
                    val avgRowHeight = laidOutArea.toFloat() / laidOutRows.coerceAtLeast(1)
                    val scrollOffset = (firstRow * avgRowHeight) - first.offset.y
                    val scrollRange = totalRows * avgRowHeight
                    val viewportHeight = (info.viewportEndOffset - info.viewportStartOffset).toFloat()
                    val maxScroll = (scrollRange - viewportHeight).coerceAtLeast(1f)
                    val isScrollable = scrollRange > viewportHeight && totalRows > (visible.size / columns)
                    val prog = (scrollOffset / maxScroll).coerceIn(0f, 1f)
                    Triple(prog, isScrollable, total)
                }
            }

            override val progress: Float get() = metrics.first
            override val isScrollable: Boolean get() = metrics.second
            override val totalItems: Int get() = metrics.third
            override val isScrollInProgress: Boolean get() = gridState.isScrollInProgress

            override suspend fun scrollToProgress(progress: Float) {
                val info = gridState.layoutInfo
                val visible = info.visibleItemsInfo
                val total = info.totalItemsCount
                if (total == 0 || visible.isEmpty()) return
                val firstItemY = visible.first().offset.y
                val columns = visible.count { it.offset.y == firstItemY }.coerceAtLeast(1)
                val totalRows = (total + columns - 1) / columns
                val first = visible.first()
                val last = visible.last()
                val firstRow = first.index / columns
                val lastRow = last.index / columns
                val laidOutArea = abs((last.offset.y + last.size.height) - first.offset.y)
                val laidOutRows = abs(lastRow - firstRow) + 1
                val avgRowHeight = laidOutArea.toFloat() / laidOutRows.coerceAtLeast(1)
                val scrollRange = totalRows * avgRowHeight
                val viewportHeight = (info.viewportEndOffset - info.viewportStartOffset).toFloat()
                val maxScroll = (scrollRange - viewportHeight).coerceAtLeast(1f)
                val targetScrollOffset = progress * maxScroll

                val targetRow = (targetScrollOffset / avgRowHeight).toInt().coerceIn(0, totalRows - 1)
                val targetRowOffset = (targetScrollOffset - (targetRow * avgRowHeight)).roundToInt().coerceAtLeast(0)
                val targetIndex = (targetRow * columns).coerceIn(0, total - 1)
                gridState.scrollToItem(index = targetIndex, scrollOffset = targetRowOffset)
            }

            override suspend fun scrollToItem(index: Int) {
                gridState.scrollToItem(index)
            }
        }
    }
}



/**
 * MX Player / Option A Pure Butter Fast Scrollbar:
 * - Direct 1:1 instantaneous tracking during list scrolling: zero lag.
 * - Thumb-only touch target: touch events are ONLY consumed when touching the visible thumb.
 * - Zero edge hijacking: empty track touches and idle states never intercept list flings or card clicks.
 * - Visual expansion: sleek 4dp resting width expands to 8dp active pill during thumb drag.
 * - Material / MX Player 1-second linger and gentle fade-out when scrolling rests.
 */
@Composable
fun FastScrollbar(
    adapter: FastScrollAdapter,
    modifier: Modifier = Modifier,
    thumbColor: Color = LocalFreedomColors.current.accent,
    thumbWidth: Dp = 4.dp,
    thumbHeight: Dp = 52.dp,
    hitTargetWidth: Dp = 36.dp
) {
    var containerHeight by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var dragJob by remember { mutableStateOf<Job?>(null) }
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current

    val thumbHeightPx = with(density) { thumbHeight.toPx() }
    val maxScrollY = (containerHeight - thumbHeightPx).coerceAtLeast(0f)
    val currentMaxScrollY by rememberUpdatedState(maxScrollY)

    val isScrollable = adapter.isScrollable
    val isActivelyScrolling = adapter.isScrollInProgress || isDragging

    // 1:1 Instant Tracking:
    // When dragging: driven 100% by touch delta (no feedback interference from list)
    // When scrolling: driven 1:1 by list scroll offset with 0ms animation lag
    val currentThumbY = if (isDragging) {
        dragOffsetY
    } else {
        (adapter.progress * maxScrollY).coerceIn(0f, maxScrollY)
    }

    // MX Player / Material 3 smooth linger & auto-fade
    val alphaAnim = remember { Animatable(0f) }

    LaunchedEffect(isActivelyScrolling, isScrollable) {
        if (!isScrollable) {
            alphaAnim.animateTo(0f, animationSpec = tween(durationMillis = 150))
        } else if (isActivelyScrolling) {
            alphaAnim.snapTo(1f)
        } else {
            // Linger for 1000ms after coming to a complete rest, then gently fade out
            delay(1000)
            alphaAnim.animateTo(0f, animationSpec = tween(durationMillis = 250))
        }
    }

    // Outer container: fills height, measures bounds, but NEVER captures touch events on empty track
    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(hitTargetWidth)
            .onSizeChanged { containerHeight = it.height.toFloat() }
    ) {
        // Only render the thumb and its hitbox when the scrollbar is actually visible
        if (isScrollable && containerHeight > thumbHeightPx && alphaAnim.value > 0.01f) {
            val freedomColors = LocalFreedomColors.current
            val animatedWidth by animateDpAsState(
                targetValue = if (isDragging) 8.dp else thumbWidth,
                animationSpec = tween(durationMillis = 150),
                label = "thumbWidthAnim"
            )

            // Hit target box: strictly confined to the thumb's current vertical position
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .graphicsLayer {
                        translationY = currentThumbY
                        alpha = alphaAnim.value
                    }
                    .width(hitTargetWidth)
                    .height(thumbHeight)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = { _ ->
                                isDragging = true
                                dragOffsetY = currentThumbY
                            },
                            onDragEnd = {
                                isDragging = false
                                dragJob?.cancel()
                            },
                            onDragCancel = {
                                isDragging = false
                                dragJob?.cancel()
                            }
                        ) { change, dragAmount ->
                            change.consume()
                            val limit = currentMaxScrollY
                            val newY = (dragOffsetY + dragAmount).coerceIn(0f, limit)
                            dragOffsetY = newY
                            val progress = if (limit > 0f) newY / limit else 0f
                            dragJob?.cancel()
                            dragJob = coroutineScope.launch {
                                adapter.scrollToProgress(progress)
                            }
                        }
                    }
            ) {
                // Visual thumb pill: aligned to the right edge with smooth expansion
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 2.dp)
                        .width(animatedWidth)
                        .height(thumbHeight)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(
                            if (isDragging) thumbColor else thumbColor.copy(alpha = 0.65f)
                        )
                        .then(
                            if (isDragging) {
                                Modifier.border(
                                    width = 0.5.dp,
                                    color = freedomColors.outlineVariant,
                                    shape = RoundedCornerShape(percent = 50)
                                )
                            } else Modifier
                        )
                )
            }
        }
    }
}


/**
 * Backward-compatible drop-in wrapper for LazyListState
 */
@Composable
fun LazyListFastScrollbar(
    listState: LazyListState,
    modifier: Modifier = Modifier,
    thumbColor: Color = LocalFreedomColors.current.accent
) {
    val adapter = rememberLazyListScrollAdapter(listState)
    FastScrollbar(adapter = adapter, modifier = modifier, thumbColor = thumbColor)
}

/**
 * Backward-compatible drop-in wrapper for LazyGridState
 */
@Composable
fun LazyGridFastScrollbar(
    gridState: LazyGridState,
    modifier: Modifier = Modifier,
    thumbColor: Color = LocalFreedomColors.current.accent
) {
    val adapter = rememberLazyGridScrollAdapter(gridState)
    FastScrollbar(adapter = adapter, modifier = modifier, thumbColor = thumbColor)
}
