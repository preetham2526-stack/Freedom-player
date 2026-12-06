package com.freedom.player.core.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Segmented timeline progress bar:
 * - Directional touch hitbox: 0dp upward expansion (hard ceiling protecting buttons/chips above),
 *   generous downward expansion into safe bottom margins/bezel for effortless thumb grabbing.
 * - Zero layout shift: reports exact [barContainerHeight] (16dp) to parent layout; siblings never move.
 * - Authentic YouTube Thin aesthetic: razor-thin resting track (~2dp) with thumb collapsed at rest,
 *   smoothly blooming into prominent scrubber with glowing halo only during active drag.
 * - Intentional Fine Scrubbing: directional lock ignores vertical wobble <40dp (pure 1:1 scrubbing),
 *   triggers speed scaling only on deliberate pull-away with tactile haptic feedback.
 * - Mathematical Single Source of Truth: powered by [SeekbarTrackGeometry] across all 7 styles.
 */
@Composable
fun FreedomProgressBar(
    progress: Float,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onTapSeek: ((Float) -> Unit)? = null,
    onSeekStarted: (() -> Unit)? = null,
    onSeekEnded: ((Float) -> Unit)? = null,
    onFineScrubHaptic: (() -> Unit)? = null,
    chapterBoundaries: List<Float> = emptyList(),
    bookmarkFractions: List<Float> = emptyList(),
    activeColor: Color = Color(0xFFFF0000),
    inactiveColor: Color = Color.White.copy(alpha = 0.3f),
    pinColor: Color = Color(0xFFE5C158).copy(alpha = 0.82f),
    gap: Dp = 4.dp,
    style: String = "youtube",
    thicknessMode: String = "medium",
    pinStyle: String = SeekbarPinDefaults.PIN_STYLE_AUTO,
    pinSizeMode: String = SeekbarPinDefaults.PIN_SIZE_AUTO,
    pinExcitedSizeMode: String = SeekbarPinDefaults.PIN_EXCITED_SIZE_AUTO,
    pinColorMode: String = SeekbarPinDefaults.PIN_COLOR_AUTO,
    capsuleHousingStyle: String = "frosted_dark",
    hasOuterPillHousing: Boolean = false,
    outerPillSpec: PillSpec? = null,
    themeAccentColor: Color = activeColor,
    previewExcited: Boolean = false,
    tapToSeek: Boolean = true,
    enableFineScrubbing: Boolean = true,
    scrubbingEngine: String = "youtube",
    mpvSeekPrecision: String = "fast",
    barContainerHeight: Dp = 48.dp,
    trackCenterY: Dp? = null,
    interactive: Boolean = true,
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

    // While dragging, thumb tracks finger smoothly
    val currentProgress = (if (isDragging) dragFraction else progress).coerceIn(0f, 1f)

    // Animated thumb bloom factor for authentic YouTube appearance (0f at rest in thin mode, 1f when dragged/excited)
    val isExcited = isDragging || previewExcited
    val thumbBloomFraction by animateFloatAsState(
        targetValue = if (isExcited) 1f else 0f,
        animationSpec = tween(durationMillis = 140),
        label = "thumbBloom"
    )

    val isWavyStyle = style.equals("m3_wavy", ignoreCase = true)
    val wavyPhase by if (isWavyStyle && isExcited) {
        val transition = rememberInfiniteTransition(label = "m3WavyTransition")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1100, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "m3WavyPhase"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    val effectiveThickness = remember(thicknessMode, density) {
        val customValue = thicknessMode.removePrefix("custom_").toFloatOrNull() ?: thicknessMode.toFloatOrNull()
        if (customValue != null) {
            with(density) { customValue.coerceIn(1f, 16f).dp.toPx() }
        } else {
            when (thicknessMode.lowercase()) {
                "thin" -> with(density) { 1.8.dp.toPx() }
                "thick" -> with(density) { 7.dp.toPx() }
                else -> with(density) { 4.dp.toPx() }
            }
        }
    }

    val trackInsetDp = remember(style, thicknessMode) {
        SeekbarTrackGeometry.resolveStyleTrackInsetDp(style, thicknessMode)
    }
    val trackInsetPx = with(density) { trackInsetDp.dp.toPx() }

    val isCapsuleGrooveStyle = style.equals("capsule_groove", ignoreCase = true)
    val effectiveThicknessDp = effectiveThickness / density.density
    val grooveSlotHDp = (effectiveThicknessDp * 1.35f).coerceIn(if (interactive) 3f else 2f, 18f)
    val grooveDotRestRDp = (grooveSlotHDp * 0.95f).coerceAtLeast(if (interactive) 4.5f else 2.2f)
    val grooveMinShellDp = if (interactive) 26f else 12f
    val grooveExtraPadDp = if (interactive) 22f else (grooveSlotHDp * 1.5f)
    val grooveDotClearanceDp = if (interactive) 12f else 5f
    val grooveShellHDp = maxOf(grooveMinShellDp, grooveSlotHDp + grooveExtraPadDp, grooveDotRestRDp * 2f + grooveDotClearanceDp)
    val housingKey = capsuleHousingStyle.trim().lowercase()
    val resolvedHousingSpec: PillSpec? = if (!isCapsuleGrooveStyle) {
        null
    } else if (outerPillSpec != null) {
        outerPillSpec.copy(
            heightDp = grooveShellHDp,
            widthDp = null,
            cornerRadiusDp = grooveShellHDp / 2f,
            paddingHDp = 0f,
            paddingVDp = 0f
        )
    } else if (hasOuterPillHousing || housingKey == "none") {
        null
    } else {
        when (housingKey) {
            "obsidian" -> PillRecipe.pitchBlackOled()
            "glass_light", "frosted_white" -> PillRecipe.frostedWhite()
            "brushed_metal", "infuse_onyx" -> PillRecipe.infuseCinema()
            "liquid_glass" -> PillRecipe.legitAppleLiquid()
            else -> PillRecipe.iosAvPlayer()
        }.copy(
            heightDp = grooveShellHDp,
            widthDp = null,
            cornerRadiusDp = grooveShellHDp / 2f,
            paddingHDp = 0f,
            paddingVDp = 0f
        )
    }

    val containerHeight = if (interactive) {
        if (isCapsuleGrooveStyle) maxOf(barContainerHeight.coerceAtLeast(48.dp), (grooveShellHDp + 8f).dp)
        else barContainerHeight.coerceAtLeast(48.dp)
    } else {
        if (isCapsuleGrooveStyle) maxOf(barContainerHeight, grooveShellHDp.dp)
        else barContainerHeight
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(containerHeight)
            .then(
                if (interactive) {
                    Modifier.pointerInput(tapToSeek, enableFineScrubbing, scrubbingEngine, mpvSeekPrecision, trackCenterY, containerHeight, trackInsetPx, onPullUpFilmstrip) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val pointerId = down.id
                    var lastLiveSeekAt = System.currentTimeMillis()
                    var hasDragged = false

                    val trackYInTouchBox = trackCenterY?.toPx() ?: (containerHeight.toPx() / 2f)

                    // Instant grab on touch-down: Thumb immediately blooms and locks to finger!
                    isDragging = true
                    isFineScrubbing = false
                    scrubSpeedMultiplier = 1f

                    val pointerWidthPx = size.width.toFloat()
                    val usableWidth = (pointerWidthPx - 2f * trackInsetPx).coerceAtLeast(1f)
                    val initialFrac = if (usableWidth > 1f) {
                        ((down.position.x - trackInsetPx) / usableWidth).coerceIn(0f, 1f)
                    } else progress
                    dragFraction = initialFrac
                    fingerX = down.position.x
                    fingerY = down.position.y
                    onSeekStarted?.invoke()
                    onSeek(dragFraction)

                    var currentOffset = down.position

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break

                        if (change.changedToUpIgnoreConsumed()) {
                            change.consume()
                            isDragging = false
                            isFineScrubbing = false
                            if (!hasDragged && onTapSeek != null) {
                                onTapSeek(dragFraction)
                            }
                            onSeekEnded?.invoke(dragFraction)
                            break
                        }

                        if (change.isConsumed) {
                            isDragging = false
                            isFineScrubbing = false
                            onSeekEnded?.invoke(dragFraction)
                            break
                        }

                        change.consume()
                        if (usableWidth > 1f) {
                            hasDragged = true
                            fingerX = change.position.x
                            fingerY = change.position.y

                            // Intentional fine scrubbing: measure upward pull distance from the track center
                            val pullUpPx = (trackYInTouchBox - change.position.y).coerceAtLeast(0f)
                            val pullUpDp = pullUpPx / density.density

                            // YouTube Pull-Up Filmstrip Gallery trigger: upward pull > 48dp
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
                                    else -> 1.0f // 100% 1:1 pure scrubbing under 38dp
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
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        if (resolvedHousingSpec != null) {
            FreedomPill(
                spec = resolvedHousingSpec,
                hasPill = true,
                clipContent = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(grooveShellHDp.dp)
            ) {}
        }
        Canvas(
            modifier = if (resolvedHousingSpec != null) {
                Modifier
                    .fillMaxWidth()
                    .height(grooveShellHDp.dp)
            } else {
                Modifier.fillMaxSize()
            }
        ) {
            widthPx = size.width

            // Track vertical center inside container
            val y = if (resolvedHousingSpec != null) size.height / 2f else (trackCenterY?.toPx() ?: (size.height / 2f))

            // Single source of truth: compute geometry once (0dp inset, full-width track)
            val layout = SeekbarTrackGeometry.compute(
                widthPx = size.width,
                currentProgress = currentProgress,
                chapterBoundaries = chapterBoundaries,
                bookmarkFractions = bookmarkFractions,
                gapPx = gapPx,
                trackInsetPx = trackInsetPx
            )
            var activeThumbX = layout.thumbX

            val (baseRestRadius, baseExcitedRadius) = when (thicknessMode.lowercase()) {
                "thin" -> with(density) { 4.dp.toPx() to 7.dp.toPx() }
                "thick" -> with(density) { 8.dp.toPx() to 10.dp.toPx() }
                else -> {
                    val customValue = thicknessMode.removePrefix("custom_").toFloatOrNull() ?: thicknessMode.toFloatOrNull()
                    if (customValue != null) {
                        val resting = (customValue * 1.4f).coerceIn(3.5f, 12f)
                        val active = resting + 2.5f
                        with(density) { resting.dp.toPx() to active.dp.toPx() }
                    } else {
                        with(density) { 6.dp.toPx() to 8.5.dp.toPx() }
                    }
                }
            }
            val baseRadius = baseRestRadius + (baseExcitedRadius - baseRestRadius) * thumbBloomFraction

            // Universal high-contrast MPV charcoal trough base layer
            val charcoalTroughColor = Color.Black.copy(alpha = 0.50f)
            val troughSheenColor = inactiveColor

            // Reusable bookmark patch renderer flush inside track
            val drawBookmarkPatch: (Float, Float, Dp, Boolean) -> Unit = { bx, trackHeight, customWidth, isRounded ->
                val pWidth = with(density) { customWidth.toPx() }
                val pHeight = trackHeight
                val pTop = y - pHeight / 2f
                val pLeft = (bx - pWidth / 2f).coerceIn(0f, (size.width - pWidth).coerceAtLeast(0f))
                val cornerRadius = if (isRounded) CornerRadius(with(density) { 1.5.dp.toPx() }) else CornerRadius.Zero

                drawRoundRect(
                    color = pinColor,
                    topLeft = Offset(pLeft, pTop),
                    size = Size(pWidth, pHeight),
                    cornerRadius = cornerRadius
                )
            }

            when (style.lowercase()) {
                "mx" -> {
                    // MX Player Pro: Framed rectangular flat bar with 1px border
                    val barHeight = when (thicknessMode.lowercase()) {
                        "thin" -> with(density) { 5.dp.toPx() }
                        "thick" -> with(density) { 11.dp.toPx() }
                        else -> {
                            val customValue = thicknessMode.removePrefix("custom_").toFloatOrNull() ?: thicknessMode.toFloatOrNull()
                            if (customValue != null) {
                                with(density) { customValue.coerceIn(3f, 16f).dp.toPx() }
                            } else {
                                with(density) { 8.dp.toPx() }
                            }
                        }
                    }
                    val top = y - barHeight / 2f
                    val strokeWidth = with(density) { 0.65.dp.toPx() }.coerceAtLeast(1f)
                    val frameColor = Color.White.copy(alpha = 0.35f)
                    val usableW = (size.width - 2f * trackInsetPx).coerceAtLeast(0f)

                    // 1. Solid flat rectangular fill across segments (hollow transparent interior inside frame)
                    layout.segments.forEach { seg ->
                        if (seg.fillWidth > 0f) {
                            drawRect(
                                color = activeColor,
                                topLeft = Offset(seg.startX, top),
                                size = Size(seg.fillWidth, barHeight)
                            )
                        }
                    }

                    // 2. Chapter dividers connecting top & bottom borders
                    if (layout.chapterNotchXs.isNotEmpty()) {
                        val notchExt = with(density) { 1.5.dp.toPx() }
                        val dividerColor = Color.White.copy(alpha = 0.45f)
                        layout.chapterNotchXs.forEach { cx ->
                            drawLine(
                                color = dividerColor,
                                start = Offset(cx, top - notchExt),
                                end = Offset(cx, top + barHeight + notchExt),
                                strokeWidth = strokeWidth
                            )
                        }
                    }

                    // 3. Bookmarks: Definite solid yellow block flush inside frame
                    layout.bookmarkXs.forEach { bx ->
                        drawBookmarkPatch(bx, barHeight, 7.dp, false)
                    }

                    // 4. Outer thin border frame
                    drawRect(
                        color = frameColor,
                        topLeft = Offset(trackInsetPx, top),
                        size = Size(usableW, barHeight),
                        style = Stroke(width = strokeWidth)
                    )

                    // 5. Active scrub line on drag: Removed per user mandate (eliminated legacy vertical needle)
                }

                "flow" -> {
                    // Segmented Pill Blocks: Discrete rounded capsule blocks even when chapters are off
                    val flowColors = listOf(
                        activeColor,
                        Color(0xFF00E5FF),
                        Color(0xFFA855F7),
                        Color(0xFF10B981)
                    )
                    val blockH = (effectiveThickness * 1.8f).coerceIn(
                        with(density) { 6.dp.toPx() },
                        with(density) { 12.dp.toPx() }
                    ) + with(density) { 2.dp.toPx() } * thumbBloomFraction
                    val blockTop = y - blockH / 2f
                    val blockCorner = CornerRadius(blockH / 2f, blockH / 2f)
                    val hasChapters = chapterBoundaries.size > 2
                    val blockBounds = if (hasChapters) {
                        chapterBoundaries
                    } else {
                        List(17) { it / 16f }
                    }
                    val blockLayout = SeekbarTrackGeometry.compute(
                        widthPx = size.width,
                        currentProgress = currentProgress,
                        chapterBoundaries = blockBounds,
                        bookmarkFractions = bookmarkFractions,
                        gapPx = with(density) { 4.dp.toPx() },
                        trackInsetPx = 0f
                    )

                    blockLayout.segments.forEach { seg ->
                        val segColor = if (hasChapters) flowColors[seg.index % flowColors.size] else activeColor
                        if (seg.width > 0f) {
                            val pillPath = Path().apply {
                                addRoundRect(RoundRect(seg.startX, blockTop, seg.endX, blockTop + blockH, blockCorner))
                            }
                            drawRoundRect(
                                color = Color.Black.copy(alpha = 0.40f),
                                topLeft = Offset(seg.startX, blockTop),
                                size = Size(seg.width, blockH),
                                cornerRadius = blockCorner
                            )
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.20f),
                                topLeft = Offset(seg.startX, blockTop),
                                size = Size(seg.width, blockH),
                                cornerRadius = blockCorner
                            )
                            if (seg.fillWidth > 0f) {
                                clipPath(pillPath) {
                                    drawRect(
                                        color = segColor,
                                        topLeft = Offset(seg.startX, blockTop),
                                        size = Size(seg.fillWidth, blockH)
                                    )
                                }
                            }
                        }
                    }

                    // Bookmarks
                    blockLayout.bookmarkXs.forEach { bx ->
                        drawBookmarkPatch(bx, blockH, 5.dp, true)
                    }

                    // No protruding dot at rest unless user explicitly customizes pin
                    activeThumbX = drawCircularSeekbarPin(
                        centerY = y,
                        progress = currentProgress,
                        thumbBloomFraction = thumbBloomFraction,
                        isDragging = isDragging,
                        isFineScrubbing = isFineScrubbing,
                        autoRestRadiusPx = 0f,
                        autoExcitedRadiusPx = 0f,
                        autoPinStyle = SeekbarPinDefaults.PIN_STYLE_SOLID,
                        autoPinColor = Color.White,
                        autoHaloColor = activeColor,
                        autoBorderColor = Color.Transparent,
                        autoBorderWidthPx = 0f,
                        autoHaloExtraPx = with(density) { 6.dp.toPx() },
                        autoHaloAlpha = 0.35f,
                        customPinStyle = pinStyle,
                        customPinSizeMode = pinSizeMode,
                        customPinExcitedSizeMode = pinExcitedSizeMode,
                        customPinColorMode = pinColorMode,
                        trackActiveColor = activeColor,
                        themeAccentColor = themeAccentColor
                    )
                }

                "mpv" -> {
                    // MPV Player Classic: Crisp flat rectangular bar with hollow outline, chapter ticks & vertical handle
                    val barHeight = effectiveThickness
                    val top = y - barHeight / 2f
                    val bgBorderColor = Color.White.copy(alpha = 0.22f)
                    val strokeWidth = with(density) { 0.75.dp.toPx() }.coerceAtLeast(1f)

                    layout.segments.forEach { seg ->
                        drawRect(bgBorderColor, Offset(seg.startX, top), Size(seg.width, barHeight), style = Stroke(strokeWidth))

                        if (seg.fillWidth > 0f) {
                            drawRect(activeColor, Offset(seg.startX, top), Size(seg.fillWidth, barHeight))
                        }
                    }

                    // Chapter divider ticks
                    if (layout.chapterNotchXs.isNotEmpty()) {
                        val notchExt = with(density) { 1.5.dp.toPx() }
                        val dividerColor = Color.White.copy(alpha = 0.75f)
                        layout.chapterNotchXs.forEach { cx ->
                            drawLine(dividerColor, Offset(cx, top - notchExt), Offset(cx, top + barHeight + notchExt), strokeWidth = with(density) { 1.25.dp.toPx() })
                        }
                    }

                    // Bookmarks
                    layout.bookmarkXs.forEach { bx ->
                        drawBookmarkPatch(bx, barHeight, 6.dp, false)
                    }

                    // Vertical slider handle (flushed inside track edges)
                    val handleWidth = with(density) { (if (isDragging) 6.dp else 4.dp).toPx() }
                    val handleHeight = barHeight + with(density) { (if (isDragging) 8.dp else 5.dp).toPx() }
                    val handleTop = y - handleHeight / 2f
                    val flushHandleCenterX = SeekbarTrackGeometry.computeFlushThumbCenterX(size.width, currentProgress, handleWidth / 2f)
                    activeThumbX = flushHandleCenterX
                    val handleLeft = flushHandleCenterX - handleWidth / 2f

                    drawRect(Color.White, Offset(handleLeft, handleTop), Size(handleWidth, handleHeight))
                    drawRect(Color.Black.copy(alpha = 0.65f), Offset(handleLeft, handleTop), Size(handleWidth, handleHeight), style = Stroke(with(density) { 1.dp.toPx() }))
                }

                "mpv-android", "mpv_android" -> {
                    // mpv-android: Neutral track with charcoal trough base, crisp active fill, circular thumb inheriting line color & proportional size
                    val trackHeight = effectiveThickness
                    val top = y - trackHeight / 2f
                    val neutralTrackColor = Color(0xFF8A8A8A).copy(alpha = 0.65f)
                    val restingThumbR = (effectiveThickness * 1.5f).coerceIn(
                        with(density) { 5.dp.toPx() },
                        with(density) { 11.dp.toPx() }
                    )
                    val activeThumbR = restingThumbR + with(density) { 2.dp.toPx() }
                    val thumbRadius = restingThumbR + (activeThumbR - restingThumbR) * thumbBloomFraction

                    layout.segments.forEach { seg ->
                        drawRect(charcoalTroughColor, Offset(seg.startX, top), Size(seg.width, trackHeight))
                        drawRect(neutralTrackColor, Offset(seg.startX, top), Size(seg.width, trackHeight))
                        if (seg.fillWidth > 0f) {
                            drawRect(activeColor, Offset(seg.startX, top), Size(seg.fillWidth, trackHeight))
                        }
                    }

                    // Chapter notch cuts
                    if (layout.chapterNotchXs.isNotEmpty()) {
                        val notchExt = with(density) { 2.dp.toPx() }
                        val notchColor = Color.Black.copy(alpha = 0.85f)
                        layout.chapterNotchXs.forEach { cx ->
                            drawLine(notchColor, Offset(cx, top - notchExt), Offset(cx, top + trackHeight + notchExt), strokeWidth = with(density) { 1.5.dp.toPx() })
                        }
                    }

                    // Bookmarks
                    layout.bookmarkXs.forEach { bx ->
                        drawBookmarkPatch(bx, trackHeight, 6.dp, false)
                    }

                    // Thumb (flushed inside track edges, inherits activeColor from the line)
                    activeThumbX = drawCircularSeekbarPin(
                        centerY = y,
                        progress = currentProgress,
                        thumbBloomFraction = thumbBloomFraction,
                        isDragging = isDragging,
                        isFineScrubbing = isFineScrubbing,
                        autoRestRadiusPx = restingThumbR,
                        autoExcitedRadiusPx = activeThumbR,
                        autoPinStyle = SeekbarPinDefaults.PIN_STYLE_BORDERED,
                        autoPinColor = activeColor,
                        autoHaloColor = activeColor,
                        autoBorderColor = Color.Black.copy(alpha = 0.35f),
                        autoBorderWidthPx = with(density) { 1.dp.toPx() },
                        autoHaloExtraPx = with(density) { 8.dp.toPx() },
                        autoHaloAlpha = 0.25f,
                        customPinStyle = pinStyle,
                        customPinSizeMode = pinSizeMode,
                        customPinExcitedSizeMode = pinExcitedSizeMode,
                        customPinColorMode = pinColorMode,
                        trackActiveColor = activeColor,
                        themeAccentColor = themeAccentColor
                    )
                }

                "minimal" -> {
                    // Minimal: Ultra-thin hairline with ZERO thumb at rest; micro-dot blooms only on drag
                    val minimalThickness = with(density) { 1.5.dp.toPx() }

                    layout.segments.forEach { seg ->
                        drawLine(charcoalTroughColor, Offset(seg.startX, y), Offset(seg.endX, y), minimalThickness, StrokeCap.Round)
                        drawLine(troughSheenColor, Offset(seg.startX, y), Offset(seg.endX, y), minimalThickness, StrokeCap.Round)
                        if (seg.fillWidth > 0f) {
                            drawLine(activeColor, Offset(seg.startX, y), Offset(seg.fillEndX, y), minimalThickness, StrokeCap.Round)
                        }
                    }

                    // Bookmarks
                    layout.bookmarkXs.forEach { bx ->
                        drawBookmarkPatch(bx, minimalThickness, 5.dp, true)
                    }

                    activeThumbX = drawCircularSeekbarPin(
                        centerY = y,
                        progress = currentProgress,
                        thumbBloomFraction = thumbBloomFraction,
                        isDragging = isDragging,
                        isFineScrubbing = isFineScrubbing,
                        autoRestRadiusPx = 0f,
                        autoExcitedRadiusPx = with(density) { 4.5.dp.toPx() },
                        autoPinStyle = SeekbarPinDefaults.PIN_STYLE_SOLID,
                        autoPinColor = Color.White,
                        autoHaloColor = activeColor,
                        autoBorderColor = Color.Transparent,
                        autoBorderWidthPx = 0f,
                        autoHaloExtraPx = with(density) { 6.dp.toPx() },
                        autoHaloAlpha = 0.30f,
                        customPinStyle = pinStyle,
                        customPinSizeMode = pinSizeMode,
                        customPinExcitedSizeMode = pinExcitedSizeMode,
                        customPinColorMode = pinColorMode,
                        trackActiveColor = activeColor,
                        themeAccentColor = themeAccentColor
                    )
                }

                "gradient" -> {
                    // Gradient Glow: Rounded pill with multi-stop neon gradient fill & soft outer glow
                    val gradThickness = (effectiveThickness * 1.4f).coerceIn(
                        with(density) { 5.dp.toPx() },
                        with(density) { 10.dp.toPx() }
                    )
                    val gradientBrush = Brush.horizontalGradient(
                        listOf(activeColor, Color(0xFF00E5FF), Color(0xFFB388FF)),
                        startX = trackInsetPx,
                        endX = (size.width - trackInsetPx).coerceAtLeast(trackInsetPx + 1f)
                    )

                    layout.segments.forEach { seg ->
                        drawLine(charcoalTroughColor, Offset(seg.startX, y), Offset(seg.endX, y), gradThickness, StrokeCap.Round)
                        drawLine(troughSheenColor, Offset(seg.startX, y), Offset(seg.endX, y), gradThickness, StrokeCap.Round)
                        if (seg.fillWidth > 0f) {
                            drawLine(
                                color = Color(0xFF00E5FF).copy(alpha = 0.24f),
                                start = Offset(seg.startX, y),
                                end = Offset(seg.fillEndX, y),
                                strokeWidth = gradThickness + with(density) { 5.dp.toPx() },
                                cap = StrokeCap.Round
                            )
                            drawLine(gradientBrush, Offset(seg.startX, y), Offset(seg.fillEndX, y), strokeWidth = gradThickness, cap = StrokeCap.Round)
                        }
                    }

                    // Bookmarks
                    layout.bookmarkXs.forEach { bx ->
                        drawBookmarkPatch(bx, gradThickness, 7.dp, true)
                    }

                    activeThumbX = drawCircularSeekbarPin(
                        centerY = y,
                        progress = currentProgress,
                        thumbBloomFraction = thumbBloomFraction,
                        isDragging = isDragging,
                        isFineScrubbing = isFineScrubbing,
                        autoRestRadiusPx = with(density) { 5.dp.toPx() },
                        autoExcitedRadiusPx = with(density) { 7.dp.toPx() },
                        autoPinStyle = SeekbarPinDefaults.PIN_STYLE_SOLID,
                        autoPinColor = Color.White,
                        autoHaloColor = Color(0xFF00E5FF),
                        autoBorderColor = Color.Transparent,
                        autoBorderWidthPx = 0f,
                        autoHaloExtraPx = with(density) { 8.dp.toPx() },
                        autoHaloAlpha = 0.35f,
                        customPinStyle = pinStyle,
                        customPinSizeMode = pinSizeMode,
                        customPinExcitedSizeMode = pinExcitedSizeMode,
                        customPinColorMode = pinColorMode,
                        trackActiveColor = activeColor,
                        themeAccentColor = themeAccentColor
                    )
                }

                "capsule" -> {
                    // Cinema Capsule (True Chunky Pill): Thick rounded pill housing with smooth inner fill, no protruding dot
                    val capsuleLayout = if (chapterBoundaries.isNotEmpty()) {
                        SeekbarTrackGeometry.compute(
                            widthPx = size.width,
                            currentProgress = currentProgress,
                            chapterBoundaries = chapterBoundaries,
                            bookmarkFractions = bookmarkFractions,
                            gapPx = with(density) { 4.dp.toPx() },
                            trackInsetPx = 0f
                        )
                    } else layout

                    val trackHeightPx = (effectiveThickness * 2.2f).coerceIn(
                        with(density) { 8.dp.toPx() },
                        with(density) { 16.dp.toPx() }
                    ) + with(density) { 2.dp.toPx() } * thumbBloomFraction
                    val trackTop = y - trackHeightPx / 2f
                    val cornerRadius = CornerRadius(trackHeightPx / 2f, trackHeightPx / 2f)
                    val fillColor = if (isDragging && isFineScrubbing) Color(0xFF64FFDA) else activeColor

                    capsuleLayout.segments.forEach { seg ->
                        if (seg.width > 0f) {
                            val pillPath = Path().apply {
                                addRoundRect(RoundRect(seg.startX, trackTop, seg.endX, trackTop + trackHeightPx, cornerRadius))
                            }
                            drawRoundRect(
                                color = Color.Black.copy(alpha = 0.42f),
                                topLeft = Offset(seg.startX, trackTop),
                                size = Size(seg.width, trackHeightPx),
                                cornerRadius = cornerRadius
                            )
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.20f),
                                topLeft = Offset(seg.startX, trackTop),
                                size = Size(seg.width, trackHeightPx),
                                cornerRadius = cornerRadius
                            )
                            if (seg.fillWidth > 0f) {
                                clipPath(pillPath) {
                                    drawRoundRect(
                                        color = fillColor,
                                        topLeft = Offset(seg.startX, trackTop),
                                        size = Size(seg.fillWidth.coerceAtLeast(trackHeightPx), trackHeightPx),
                                        cornerRadius = cornerRadius
                                    )
                                }
                            }
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.28f),
                                topLeft = Offset(seg.startX, trackTop),
                                size = Size(seg.width, trackHeightPx),
                                cornerRadius = cornerRadius,
                                style = Stroke(width = with(density) { 1.dp.toPx() })
                            )
                        }
                    }

                    capsuleLayout.bookmarkXs.forEach { bx ->
                        drawBookmarkPatch(bx, trackHeightPx, 3.dp, true)
                    }

                    activeThumbX = drawCircularSeekbarPin(
                        centerY = y,
                        progress = currentProgress,
                        thumbBloomFraction = thumbBloomFraction,
                        isDragging = isDragging,
                        isFineScrubbing = isFineScrubbing,
                        autoRestRadiusPx = 0f,
                        autoExcitedRadiusPx = 0f,
                        autoPinStyle = SeekbarPinDefaults.PIN_STYLE_SOLID,
                        autoPinColor = activeColor,
                        autoHaloColor = activeColor,
                        autoBorderColor = Color.Transparent,
                        autoBorderWidthPx = 0f,
                        autoHaloExtraPx = with(density) { 6.dp.toPx() },
                        autoHaloAlpha = 0.22f,
                        customPinStyle = pinStyle,
                        customPinSizeMode = pinSizeMode,
                        customPinExcitedSizeMode = pinExcitedSizeMode,
                        customPinColorMode = pinColorMode,
                        trackActiveColor = activeColor,
                        themeAccentColor = themeAccentColor
                    )
                }

                "capsule_groove" -> {
                    // Capsule Groove (3D): Outer housing is rendered by FreedomPill (Studio Pill or PillRecipes); draw concentric carved slot + rounded dot
                    val hasHousing = resolvedHousingSpec != null || hasOuterPillHousing
                    val padX = if (hasHousing) with(density) { ((grooveShellHDp - grooveSlotHDp) / 2f).coerceAtLeast(4f).dp.toPx() } else 0f
                    val slotH = with(density) { grooveSlotHDp.dp.toPx() }
                    val slotTop = y - slotH / 2f
                    val slotCorner = CornerRadius(slotH / 2f, slotH / 2f)
                    val fillColor = if (isDragging && isFineScrubbing) Color(0xFF64FFDA) else activeColor
                    val innerLayout = SeekbarTrackGeometry.compute(
                        widthPx = size.width,
                        currentProgress = currentProgress,
                        chapterBoundaries = chapterBoundaries,
                        bookmarkFractions = bookmarkFractions,
                        gapPx = with(density) { 4.dp.toPx() },
                        trackInsetPx = padX
                    )
                    val slotInnerShadow = Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.72f),
                        0.35f to Color.Black.copy(alpha = 0.52f),
                        1.0f to Color.Black.copy(alpha = 0.38f),
                        startY = slotTop,
                        endY = slotTop + slotH
                    )

                    innerLayout.segments.forEach { seg ->
                        if (seg.width > 0f) {
                            val slotPath = Path().apply {
                                addRoundRect(RoundRect(seg.startX, slotTop, seg.endX, slotTop + slotH, slotCorner))
                            }
                            clipPath(slotPath) {
                                // Smooth vertical inner-shadow gradient inside groove
                                drawRect(
                                    brush = slotInnerShadow,
                                    topLeft = Offset(seg.startX, slotTop),
                                    size = Size(seg.width, slotH)
                                )
                                if (seg.fillWidth > 0f) {
                                    drawRoundRect(
                                        color = fillColor,
                                        topLeft = Offset(seg.startX, slotTop),
                                        size = Size(seg.fillWidth.coerceAtLeast(slotH * 0.5f), slotH),
                                        cornerRadius = slotCorner
                                    )
                                }
                            }
                            // Subtle hairline rim around the groove
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.12f),
                                topLeft = Offset(seg.startX, slotTop),
                                size = Size(seg.width, slotH),
                                cornerRadius = slotCorner,
                                style = Stroke(width = with(density) { 0.75.dp.toPx() })
                            )
                        }
                    }

                    innerLayout.bookmarkXs.forEach { bx ->
                        drawBookmarkPatch(bx, slotH, 3.dp, true)
                    }

                    val dotRestR = with(density) { grooveDotRestRDp.dp.toPx() }
                    val dotDragR = dotRestR + with(density) { 1.5.dp.toPx() }
                    activeThumbX = drawCircularSeekbarPin(
                        centerY = y,
                        progress = currentProgress,
                        thumbBloomFraction = thumbBloomFraction,
                        isDragging = isDragging,
                        isFineScrubbing = isFineScrubbing,
                        autoRestRadiusPx = dotRestR,
                        autoExcitedRadiusPx = dotDragR,
                        autoPinStyle = SeekbarPinDefaults.PIN_STYLE_BORDERED,
                        autoPinColor = Color.White,
                        autoHaloColor = activeColor,
                        autoBorderColor = Color.Black.copy(alpha = 0.25f),
                        autoBorderWidthPx = with(density) { 1.dp.toPx() },
                        autoHaloExtraPx = with(density) { 6.dp.toPx() },
                        autoHaloAlpha = 0.25f,
                        customPinStyle = pinStyle,
                        customPinSizeMode = pinSizeMode,
                        customPinExcitedSizeMode = pinExcitedSizeMode,
                        customPinColorMode = pinColorMode,
                        trackActiveColor = activeColor,
                        themeAccentColor = themeAccentColor,
                        trackInsetOverridePx = padX
                    )
                }

                "m3_wavy" -> {
                    // Material 3 Expressive: Calm flat line at rest, waves smoothly only when dragging/excited
                    val strokeW = effectiveThickness.coerceAtLeast(with(density) { 2.dp.toPx() })
                    val trackW = (strokeW * 0.75f).coerceAtLeast(with(density) { 2.dp.toPx() })
                    val handleW = with(density) { (if (isDragging) 5.dp else 4.dp).toPx() }
                    val handleH = (strokeW * 3.5f).coerceIn(
                        with(density) { 14.dp.toPx() },
                        with(density) { 24.dp.toPx() }
                    ) + with(density) { (if (isDragging) 4.dp else 0.dp).toPx() }
                    val flushThumbX = SeekbarTrackGeometry.computeFlushThumbCenterX(size.width, currentProgress, handleW / 2f)
                    activeThumbX = flushThumbX

                    val thumbGapPx = with(density) { 4.dp.toPx() }
                    val fillColor = if (isDragging && isFineScrubbing) Color(0xFF64FFDA) else activeColor
                    val inactiveStart = (flushThumbX + handleW / 2f + thumbGapPx).coerceAtMost(size.width)
                    if (inactiveStart < size.width) {
                        drawLine(charcoalTroughColor, Offset(inactiveStart, y), Offset(size.width, y), trackW, StrokeCap.Round)
                        drawLine(troughSheenColor, Offset(inactiveStart, y), Offset(size.width, y), trackW, StrokeCap.Round)
                    }

                    val waveEnd = (flushThumbX - handleW / 2f - thumbGapPx).coerceAtLeast(0f)
                    if (waveEnd > 1f) {
                        if (thumbBloomFraction > 0.01f) {
                            val wavelengthPx = with(density) { 24.dp.toPx() }.coerceAtLeast(8f)
                            val amplitudePx = (strokeW * 0.65f).coerceIn(
                                with(density) { 2.dp.toPx() },
                                with(density) { 5.dp.toPx() }
                            ) * thumbBloomFraction
                            val path = Path()
                            val stepPx = 3f
                            var xCursor = 0f
                            while (xCursor <= waveEnd) {
                                val angle = (xCursor / wavelengthPx) * (2f * PI.toFloat()) - wavyPhase
                                val py = y + sin(angle) * amplitudePx
                                if (xCursor == 0f) path.moveTo(0f, py) else path.lineTo(xCursor, py)
                                xCursor += stepPx
                            }
                            val endAngle = (waveEnd / wavelengthPx) * (2f * PI.toFloat()) - wavyPhase
                            path.lineTo(waveEnd, y + sin(endAngle) * amplitudePx)
                            drawPath(
                                path = path,
                                color = fillColor,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                        } else {
                            drawLine(
                                color = fillColor,
                                start = Offset(0f, y),
                                end = Offset(waveEnd, y),
                                strokeWidth = strokeW,
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    if (layout.chapterNotchXs.isNotEmpty()) {
                        val notchExt = with(density) { 4.dp.toPx() }
                        val dividerColor = Color.White.copy(alpha = 0.78f)
                        layout.chapterNotchXs.forEach { cx ->
                            drawLine(
                                color = dividerColor,
                                start = Offset(cx, y - notchExt),
                                end = Offset(cx, y + notchExt),
                                strokeWidth = with(density) { 1.5.dp.toPx() }
                            )
                        }
                    }

                    layout.bookmarkXs.forEach { bx ->
                        drawBookmarkPatch(bx, trackW, 4.dp, true)
                    }

                    val handleTop = y - handleH / 2f
                    val handleLeft = flushThumbX - handleW / 2f
                    val handleCorner = CornerRadius(handleW / 2f, handleW / 2f)
                    drawRoundRect(fillColor, Offset(handleLeft, handleTop), Size(handleW, handleH), handleCorner)
                    drawRoundRect(
                        Color.Black.copy(alpha = 0.35f),
                        Offset(handleLeft, handleTop),
                        Size(handleW, handleH),
                        handleCorner,
                        style = Stroke(with(density) { 1.dp.toPx() })
                    )
                }

                "infuse" -> {
                    // Infuse / Apple TV Thick-Over-Thin: Thin translucent rail + bold glowing progress bar + clean knob
                    val railH = (effectiveThickness * 0.55f).coerceIn(
                        with(density) { 2.dp.toPx() },
                        with(density) { 4.dp.toPx() }
                    )
                    val activeH = effectiveThickness + with(density) { (if (isDragging) 1.5.dp else 0.dp).toPx() }
                    val railTop = y - railH / 2f
                    val activeTop = y - activeH / 2f
                    val fillColor = if (isDragging && isFineScrubbing) Color(0xFF64FFDA) else activeColor
                    val railColor = Color.White.copy(alpha = 0.25f)

                    layout.segments.forEach { seg ->
                        if (seg.width > 0f) {
                            drawRoundRect(
                                color = Color.Black.copy(alpha = 0.35f),
                                topLeft = Offset(seg.startX, railTop),
                                size = Size(seg.width, railH),
                                cornerRadius = CornerRadius(railH / 2f, railH / 2f)
                            )
                            drawRoundRect(
                                color = railColor,
                                topLeft = Offset(seg.startX, railTop),
                                size = Size(seg.width, railH),
                                cornerRadius = CornerRadius(railH / 2f, railH / 2f)
                            )
                        }
                        if (seg.fillWidth > 0f) {
                            drawRoundRect(
                                color = fillColor,
                                topLeft = Offset(seg.startX, activeTop),
                                size = Size(seg.fillWidth, activeH),
                                cornerRadius = CornerRadius(activeH / 2f, activeH / 2f)
                            )
                        }
                    }

                    layout.bookmarkXs.forEach { bx ->
                        drawBookmarkPatch(bx, activeH, 4.dp, true)
                    }

                    val restR = (effectiveThickness * 1.15f).coerceIn(
                        with(density) { 4.dp.toPx() },
                        with(density) { 8.dp.toPx() }
                    )
                    val dragR = restR + with(density) { 3.dp.toPx() }
                    activeThumbX = drawCircularSeekbarPin(
                        centerY = y,
                        progress = currentProgress,
                        thumbBloomFraction = thumbBloomFraction,
                        isDragging = isDragging,
                        isFineScrubbing = isFineScrubbing,
                        autoRestRadiusPx = restR,
                        autoExcitedRadiusPx = dragR,
                        autoPinStyle = SeekbarPinDefaults.PIN_STYLE_BORDERED,
                        autoPinColor = activeColor,
                        autoHaloColor = activeColor,
                        autoBorderColor = Color.White.copy(alpha = 0.85f),
                        autoBorderWidthPx = with(density) { 1.25.dp.toPx() },
                        autoHaloExtraPx = with(density) { 7.dp.toPx() },
                        autoHaloAlpha = 0.28f,
                        customPinStyle = pinStyle,
                        customPinSizeMode = pinSizeMode,
                        customPinExcitedSizeMode = pinExcitedSizeMode,
                        customPinColorMode = pinColorMode,
                        trackActiveColor = activeColor,
                        themeAccentColor = themeAccentColor
                    )
                }

                "ruler" -> {
                    // Notched Timeline Ruler: Baseline rail + rhythmic ruler ticks + crisp playhead needle
                    val baseLineH = (effectiveThickness * 0.55f).coerceIn(
                        with(density) { 1.5.dp.toPx() },
                        with(density) { 3.5.dp.toPx() }
                    )
                    val fillColor = if (isDragging && isFineScrubbing) Color(0xFF64FFDA) else activeColor
                    val fillEndX = (currentProgress * size.width).coerceIn(0f, size.width)

                    // Baseline
                    drawLine(charcoalTroughColor, Offset(0f, y), Offset(size.width, y), baseLineH, StrokeCap.Butt)
                    drawLine(troughSheenColor, Offset(0f, y), Offset(size.width, y), baseLineH, StrokeCap.Butt)
                    if (fillEndX > 0f) {
                        drawLine(fillColor, Offset(0f, y), Offset(fillEndX, y), baseLineH, StrokeCap.Butt)
                    }

                    // Ruler ticks every 10dp (major tick every 5th)
                    val tickStepPx = with(density) { 10.dp.toPx() }.coerceAtLeast(6f)
                    val minorHalfH = with(density) { 3.dp.toPx() }
                    val majorHalfH = with(density) { 5.5.dp.toPx() }
                    val tickStroke = with(density) { 1.dp.toPx() }
                    var tickIndex = 0
                    var tx = 0f
                    while (tx <= size.width) {
                        val isMajor = tickIndex % 5 == 0
                        val halfH = if (isMajor) majorHalfH else minorHalfH
                        val tickColor = if (tx <= fillEndX) fillColor.copy(alpha = 0.9f) else Color.White.copy(alpha = if (isMajor) 0.45f else 0.25f)
                        drawLine(tickColor, Offset(tx, y - halfH), Offset(tx, y + halfH), tickStroke)
                        tx += tickStepPx
                        tickIndex++
                    }

                    if (layout.chapterNotchXs.isNotEmpty()) {
                        val notchExt = with(density) { 4.dp.toPx() }
                        val dividerColor = Color.White.copy(alpha = 0.78f)
                        layout.chapterNotchXs.forEach { cx ->
                            drawLine(
                                color = dividerColor,
                                start = Offset(cx, y - notchExt),
                                end = Offset(cx, y + notchExt),
                                strokeWidth = with(density) { 1.5.dp.toPx() }
                            )
                        }
                    }

                    if (layout.chapterNotchXs.isNotEmpty()) {
                        val chapterHalfH = majorHalfH * 1.35f
                        val chapterColor = Color.White.copy(alpha = 0.85f)
                        layout.chapterNotchXs.forEach { cx ->
                            drawLine(
                                color = chapterColor,
                                start = Offset(cx, y - chapterHalfH),
                                end = Offset(cx, y + chapterHalfH),
                                strokeWidth = with(density) { 2.dp.toPx() }
                            )
                        }
                    }

                    layout.bookmarkXs.forEach { bx ->
                        drawBookmarkPatch(bx, majorHalfH * 1.6f, 4.dp, false)
                    }

                    // Playhead needle
                    val handleW = with(density) { (if (isDragging) 5.dp else 3.5.dp).toPx() }
                    val handleH = with(density) { (if (isDragging) 18.dp else 14.dp).toPx() }
                    val flushThumbX = SeekbarTrackGeometry.computeFlushThumbCenterX(size.width, currentProgress, handleW / 2f)
                    activeThumbX = flushThumbX
                    val handleLeft = flushThumbX - handleW / 2f
                    val handleTop = y - handleH / 2f
                    val corner = CornerRadius(handleW / 2f, handleW / 2f)
                    drawRoundRect(fillColor, Offset(handleLeft, handleTop), Size(handleW, handleH), corner)
                    drawRoundRect(
                        Color.Black.copy(alpha = 0.45f),
                        Offset(handleLeft, handleTop),
                        Size(handleW, handleH),
                        corner,
                        style = Stroke(with(density) { 1.dp.toPx() })
                    )
                }

                else -> {
                    // "youtube" (Authentic YouTube styling):
                    // - Flat cuts between chapters
                    // - Thin mode: thumb collapsed at rest for clean razor-thin aesthetic, blooming on drag
                    layout.segments.forEach { seg ->
                        // Inactive portion: Base charcoal trough ensures high contrast on pure white backgrounds
                        if (seg.fillEndX < seg.endX) {
                            drawLine(
                                color = charcoalTroughColor,
                                start = Offset(seg.fillEndX, y),
                                end = Offset(seg.endX, y),
                                strokeWidth = effectiveThickness,
                                cap = StrokeCap.Butt
                            )
                            drawLine(
                                color = troughSheenColor,
                                start = Offset(seg.fillEndX, y),
                                end = Offset(seg.endX, y),
                                strokeWidth = effectiveThickness,
                                cap = StrokeCap.Butt
                            )
                        }
                        // Active portion
                        if (seg.fillWidth > 0f) {
                            drawLine(
                                color = activeColor,
                                start = Offset(seg.startX, y),
                                end = Offset(seg.fillEndX, y),
                                strokeWidth = effectiveThickness,
                                cap = StrokeCap.Butt
                            )
                        }
                    }

                    // Bookmarks flush inside the track
                    layout.bookmarkXs.forEach { bx ->
                        drawBookmarkPatch(bx, effectiveThickness, 6.dp, false)
                    }

                    // YouTube thumb bloom calculation (proportional to line thickness):
                    // In "thin" mode: at rest thumb radius is 0f (completely hidden, razor-thin line),
                    // blooming smoothly to 7dp + halo on drag.
                    val isThin = thicknessMode.equals("thin", ignoreCase = true)
                    val restingRadius = if (isThin) {
                        0f
                    } else {
                        (effectiveThickness * 1.5f).coerceIn(
                            with(density) { 4.dp.toPx() },
                            with(density) { 10.dp.toPx() }
                        )
                    }
                    val activeRadius = if (isThin) {
                        with(density) { 7.dp.toPx() }
                    } else {
                        restingRadius + with(density) { 2.5.dp.toPx() }
                    }
                    activeThumbX = drawCircularSeekbarPin(
                        centerY = y,
                        progress = currentProgress,
                        thumbBloomFraction = thumbBloomFraction,
                        isDragging = isDragging,
                        isFineScrubbing = isFineScrubbing,
                        autoRestRadiusPx = restingRadius,
                        autoExcitedRadiusPx = activeRadius,
                        autoPinStyle = SeekbarPinDefaults.PIN_STYLE_SOLID,
                        autoPinColor = activeColor,
                        autoHaloColor = activeColor,
                        autoBorderColor = Color.Transparent,
                        autoBorderWidthPx = 0f,
                        autoHaloExtraPx = with(density) { 7.dp.toPx() },
                        autoHaloAlpha = 0.25f,
                        customPinStyle = pinStyle,
                        customPinSizeMode = pinSizeMode,
                        customPinExcitedSizeMode = pinExcitedSizeMode,
                        customPinColorMode = pinColorMode,
                        trackActiveColor = activeColor,
                        themeAccentColor = themeAccentColor
                    )
                }
            }

            // Guide line to finger when fine scrubbing
            if (isDragging && isFineScrubbing && fingerY < y) {
                drawLine(
                    color = Color(0xFF64FFDA).copy(alpha = 0.5f),
                    start = Offset(activeThumbX, y - baseRadius),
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

        // Floating 16:9 Thumbnail Preview (When user drags/scrubs)
        if (isDragging && thumbnailPreview != null) {
            val usableWidth = (widthPx - 2f * trackInsetPx).coerceAtLeast(1f)
            val thumbXPx = trackInsetPx + (dragFraction * usableWidth)
            Box(modifier = Modifier.align(Alignment.TopStart)) {
                thumbnailPreview(dragFraction, thumbXPx, widthPx)
            }
        }

        // Floating Fine Scrubbing Pill Badge
        if (isDragging && isFineScrubbing) {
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

/**
 * Unified circular seekbar pin renderer shared across the 7 circular-dot Landscape styles.
 * Respects [customPinStyle], [customPinSizeMode] (0dp..14dp), [customPinExcitedSizeMode] (4dp..20dp),
 * and [customPinColorMode] while keeping edge clamping strictly flush via [SeekbarTrackGeometry.computeFlushThumbCenterX].
 */
private fun DrawScope.drawCircularSeekbarPin(
    centerY: Float,
    progress: Float,
    thumbBloomFraction: Float,
    isDragging: Boolean,
    isFineScrubbing: Boolean,
    autoRestRadiusPx: Float,
    autoExcitedRadiusPx: Float,
    autoPinStyle: String,
    autoPinColor: Color,
    autoHaloColor: Color,
    autoBorderColor: Color,
    autoBorderWidthPx: Float,
    autoHaloExtraPx: Float,
    autoHaloAlpha: Float,
    customPinStyle: String,
    customPinSizeMode: String,
    customPinExcitedSizeMode: String,
    customPinColorMode: String,
    trackActiveColor: Color,
    themeAccentColor: Color,
    trackInsetOverridePx: Float = 0f
): Float {
    val restDp = parseSeekbarPinRadiusDp(
        customPinSizeMode,
        SeekbarPinDefaults.MIN_REST_RADIUS_DP,
        SeekbarPinDefaults.MAX_REST_RADIUS_DP
    )
    val excitedDp = parseSeekbarPinRadiusDp(
        customPinExcitedSizeMode,
        SeekbarPinDefaults.MIN_EXCITED_RADIUS_DP,
        SeekbarPinDefaults.MAX_EXCITED_RADIUS_DP
    )

    val restPx = restDp?.dp?.toPx() ?: autoRestRadiusPx
    val excitedPx = excitedDp?.dp?.toPx() ?: autoExcitedRadiusPx
    val currentRadius = restPx + (excitedPx - restPx) * thumbBloomFraction

    if (currentRadius <= 0.5f) {
        return SeekbarTrackGeometry.computeFlushThumbCenterX(size.width, progress, trackInsetOverridePx)
    }

    val flushThumbX = SeekbarTrackGeometry.computeFlushThumbCenterX(
        size.width,
        progress,
        currentRadius + trackInsetOverridePx
    )
    val center = Offset(flushThumbX, centerY)

    val normalizedCustomStyle = normalizeSeekbarPinStyle(customPinStyle)
    val effectiveStyle = if (normalizedCustomStyle == SeekbarPinDefaults.PIN_STYLE_AUTO) {
        autoPinStyle
    } else {
        normalizedCustomStyle
    }

    val fineScrubMint = Color(0xFF64FFDA)
    val resolvedColor = if (isDragging && isFineScrubbing) {
        fineScrubMint
    } else {
        resolveSeekbarPinColor(
            pinColorMode = customPinColorMode,
            styleDefaultColor = autoPinColor,
            trackActiveColor = trackActiveColor,
            themeAccentColor = themeAccentColor
        )
    }

    val isAutoColor = customPinColorMode.isBlank() ||
        customPinColorMode.equals(SeekbarPinDefaults.PIN_COLOR_AUTO, ignoreCase = true)
    val resolvedHaloBase = when {
        isDragging && isFineScrubbing -> fineScrubMint
        isAutoColor -> autoHaloColor
        else -> resolvedColor
    }

    if (effectiveStyle == SeekbarPinDefaults.PIN_STYLE_HALO) {
        val glowAlpha = 0.24f + 0.14f * thumbBloomFraction
        val glowExtra = 4.dp.toPx() + 5.dp.toPx() * thumbBloomFraction
        drawCircle(
            color = resolvedHaloBase.copy(alpha = glowAlpha),
            radius = currentRadius + glowExtra,
            center = center
        )
    } else if (thumbBloomFraction > 0.01f) {
        val extraPx = if (isDragging && isFineScrubbing) {
            maxOf(autoHaloExtraPx, 8.dp.toPx())
        } else {
            autoHaloExtraPx
        }
        val haloAlpha = if (isDragging && isFineScrubbing) 0.35f else autoHaloAlpha
        drawCircle(
            color = resolvedHaloBase.copy(alpha = haloAlpha * thumbBloomFraction),
            radius = currentRadius + extraPx * thumbBloomFraction,
            center = center
        )
    }

    when (effectiveStyle) {
        SeekbarPinDefaults.PIN_STYLE_RING -> {
            val strokeW = (currentRadius * 0.42f).coerceIn(2.dp.toPx(), 4.5.dp.toPx())
            val ringRadius = (currentRadius - strokeW / 2f).coerceAtLeast(1f)
            drawCircle(
                color = Color(0xFF0E1116).copy(alpha = 0.72f),
                radius = currentRadius,
                center = center
            )
            drawCircle(
                color = resolvedColor,
                radius = ringRadius,
                center = center,
                style = Stroke(width = strokeW)
            )
        }
        SeekbarPinDefaults.PIN_STYLE_BORDERED -> {
            drawCircle(color = resolvedColor, radius = currentRadius, center = center)
            val useNativeBorder = normalizedCustomStyle == SeekbarPinDefaults.PIN_STYLE_AUTO && autoBorderWidthPx > 0f
            val borderColor = if (useNativeBorder) {
                autoBorderColor
            } else if (resolvedColor.luminance() > 0.6f) {
                Color.Black.copy(alpha = 0.55f)
            } else {
                Color.White.copy(alpha = 0.90f)
            }
            val borderW = if (useNativeBorder) autoBorderWidthPx else 1.35.dp.toPx()
            val strokeRadius = (currentRadius - borderW / 2f).coerceAtLeast(1f)
            drawCircle(
                color = borderColor,
                radius = strokeRadius,
                center = center,
                style = Stroke(width = borderW)
            )
        }
        else -> {
            drawCircle(color = resolvedColor, radius = currentRadius, center = center)
        }
    }

    return flushThumbX
}
