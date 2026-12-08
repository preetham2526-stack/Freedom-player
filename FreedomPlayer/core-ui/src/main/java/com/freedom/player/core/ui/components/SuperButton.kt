package com.freedom.player.core.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.data.StudioTokenSize
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.R
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Renders the chosen Phosphor vector drawable based on variant and weight.
 */
@Composable
fun SuperButtonPhosphorIcon(
    variant: String?,
    weight: String?,
    size: Dp,
    color: Color,
    modifier: Modifier = Modifier
) {
    val resId = com.freedom.player.core.ui.settings.StudioIconVariants.resolveSuperButtonDrawable(variant, weight)
    Image(
        painter = painterResource(id = resId),
        contentDescription = "Super Button",
        colorFilter = ColorFilter.tint(color),
        modifier = modifier.size(size)
    )
}

/**
 * The Super Button: Multi-action physical corner anchor.
 * - Instant Tap: Configurable action (default Cycle Aspect Ratio)
 * - Long Touch (500ms): Configurable action (default Reset Aspect to Fit)
 * - Horizontal Drag (Left/Right): Configurable action (default Elastic 5-gear speed shifter with elevated ticks)
 * - Vertical Upward Drag: Configurable action (default Screen orientation flip)
 * - Vertical Downward Drag: Configurable action (default Picture-in-Picture)
 */
@Composable
fun SuperButton(
    currentSpeed: Float,
    isGlass: Boolean,
    sizeTier: String = StudioTokenSize.M,
    customSizeDp: Float? = null,
    iconVariant: String? = null,
    iconWeight: String? = null,
    iconScalePercent: Float? = null,
    iconSet: String = com.freedom.player.core.data.StudioIconSet.MATERIAL_3,
    pillSpec: PillSpec? = null,
    pillBg: Color = Color.White.copy(alpha = 0.10f),
    pillBorder: Color = Color.White.copy(alpha = 0.18f),
    pullDirectionLeftward: Boolean = true,
    horizontalActionId: String = "default",
    swipeUpActionId: String = "default",
    swipeDownActionId: String = "default",
    onCycleAspect: () -> Unit,
    onResetAspect: () -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onSwipeHorizontalCustom: ((String, Float) -> Unit)? = null,
    onSwipeUp: () -> Unit,
    onSwipeDown: (() -> Unit)? = null,
    onInteraction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val accentColor = LocalFreedomColors.current.playerAccent

    val superMetrics = remember(sizeTier, customSizeDp, iconVariant, iconWeight, iconScalePercent, pillSpec, isGlass) {
        val superToken = com.freedom.player.core.data.StudioToken(
            id = "super_button",
            size = sizeTier,
            sizeDp = customSizeDp,
            iconVariant = iconVariant,
            iconWeight = iconWeight,
            iconScalePercent = iconScalePercent
        )
        StudioPillSizing.resolveActionDiscMetrics(
            token = superToken,
            baseSpec = pillSpec ?: PillRecipe.legitAppleDefault(),
            hasPill = isGlass
        )
    }
    val buttonSize = superMetrics.buttonBoxDp.dp
    val discSize = superMetrics.discDp.dp
    val iconSize = superMetrics.iconDp.dp
    val effectiveDiscDp = superMetrics.discDp
    val effectiveOuterSize = superMetrics.buttonBoxDp.dp

    // Physical drag offsets
    val offsetX = remember { Animatable(0f) }
    val offsetY = remember { Animatable(0f) }

    // State tracking
    var isDraggingHorizontal by remember { mutableStateOf(false) }
    var isDraggingVerticalUp by remember { mutableStateOf(false) }
    var isDraggingVerticalDown by remember { mutableStateOf(false) }
    var showSpeedHud by remember { mutableStateOf(false) }
    val hudAlpha = remember { Animatable(1f) }
    var activeSpeedTier by remember { mutableStateOf(currentSpeed) }
    var verticalUpLatched by remember { mutableStateOf(false) }
    var verticalDownLatched by remember { mutableStateOf(false) }

    // Speed notches configuration (0.5x, 1.0x, 1.25x, 1.5x, 2.0x)
    val notchDistancesDp = remember { listOf(30f, 60f, 90f, 120f, 150f) }
    val verticalThresholdPx = with(density) { 60.dp.toPx() }

    Box(
        modifier = modifier
            .size(effectiveOuterSize)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    onInteraction?.invoke()
                    val pointerId = down.id
                    var isDragging = false
                    var isLongPressHandled = false
                    var dragLockedHorizontal = false
                    var dragLockedVerticalUp = false
                    var dragLockedVerticalDown = false
                    val touchSlop = viewConfiguration.touchSlop
                    activeSpeedTier = currentSpeed

                    // Launch standard 500ms stationary hold timer for Long Press
                    val longPressJob = scope.launch {
                        kotlinx.coroutines.delay(500L)
                        if (!isDragging) {
                            isLongPressHandled = true
                            TactileHaptics.heavyClick(view, context)
                            onResetAspect()
                        }
                    }

                    while (true) {
                        val event = awaitPointerEvent()
                        val currentPointer = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!currentPointer.pressed) {
                            currentPointer.consume()
                            break
                        }

                        val currentX = currentPointer.position.x - down.position.x
                        val currentY = currentPointer.position.y - down.position.y

                        if (!isDragging && !isLongPressHandled) {
                            if (abs(currentX) > touchSlop || abs(currentY) > touchSlop) {
                                longPressJob.cancel()
                                isDragging = true
                                currentPointer.consume()

                                if (abs(currentX) > abs(currentY) * 1.15f) {
                                    if (horizontalActionId != "disabled") {
                                        dragLockedHorizontal = true
                                        isDraggingHorizontal = true
                                        if (horizontalActionId == "default") {
                                            showSpeedHud = true
                                        }
                                    }
                                } else if (currentY < -touchSlop && abs(currentY) > abs(currentX) * 1.15f) {
                                    if (swipeUpActionId != "disabled") {
                                        dragLockedVerticalUp = true
                                        isDraggingVerticalUp = true
                                    }
                                } else if (currentY > touchSlop && abs(currentY) > abs(currentX) * 1.15f) {
                                    if (swipeDownActionId != "disabled") {
                                        dragLockedVerticalDown = true
                                        isDraggingVerticalDown = true
                                    }
                                }
                            }
                        }

                        if (isDragging && !isLongPressHandled) {
                            currentPointer.consume()
                            onInteraction?.invoke()

                            if (dragLockedHorizontal) {
                                val maxTravelPx = with(density) { 170.dp.toPx() }
                                val clampedX = currentX.coerceIn(-maxTravelPx, maxTravelPx)
                                scope.launch { offsetX.snapTo(clampedX) }

                                if (horizontalActionId == "default") {
                                    val inwardDp = with(density) { abs(clampedX).toDp().value }
                                    val newSpeed = when {
                                        inwardDp < 18f -> currentSpeed
                                        inwardDp < 45f -> 0.5f
                                        inwardDp < 75f -> 1.0f
                                        inwardDp < 105f -> 1.25f
                                        inwardDp < 135f -> 1.5f
                                        else -> 2.0f
                                    }
                                    if (newSpeed != activeSpeedTier) {
                                        activeSpeedTier = newSpeed
                                        TactileHaptics.tick(view, context)
                                    }
                                }
                            } else if (dragLockedVerticalUp) {
                                val clampedY = currentY.coerceIn(-with(density) { 90.dp.toPx() }, 0f)
                                scope.launch { offsetY.snapTo(clampedY) }
                                val reachedThreshold = abs(clampedY) >= verticalThresholdPx
                                if (reachedThreshold && !verticalUpLatched) {
                                    verticalUpLatched = true
                                    TactileHaptics.heavyClick(view, context)
                                } else if (!reachedThreshold && verticalUpLatched) {
                                    verticalUpLatched = false
                                }
                            } else if (dragLockedVerticalDown) {
                                val clampedY = currentY.coerceIn(0f, with(density) { 90.dp.toPx() })
                                scope.launch { offsetY.snapTo(clampedY) }
                                val reachedThreshold = abs(clampedY) >= verticalThresholdPx
                                if (reachedThreshold && !verticalDownLatched) {
                                    verticalDownLatched = true
                                    TactileHaptics.heavyClick(view, context)
                                } else if (!reachedThreshold && verticalDownLatched) {
                                    verticalDownLatched = false
                                }
                            }
                        }
                    }

                    longPressJob.cancel()

                    // Gesture completed
                    if (isDragging && !isLongPressHandled) {
                        if (dragLockedHorizontal) {
                            if (horizontalActionId == "default") {
                                val inwardDp = with(density) { abs(offsetX.value).toDp().value }
                                if (inwardDp >= 18f) {
                                    onSelectSpeed(activeSpeedTier)
                                }
                            } else {
                                onSwipeHorizontalCustom?.invoke(horizontalActionId, offsetX.value)
                            }
                        } else if (dragLockedVerticalUp && verticalUpLatched) {
                            onSwipeUp()
                        } else if (dragLockedVerticalDown && verticalDownLatched) {
                            onSwipeDown?.invoke()
                        }
                    } else if (!isDragging && !isLongPressHandled) {
                        TactileHaptics.click(view, context)
                        onCycleAspect()
                    }

                    // Spring back to resting position
                    scope.launch {
                        isDraggingVerticalUp = false
                        isDraggingVerticalDown = false
                        verticalUpLatched = false
                        verticalDownLatched = false
                        launch {
                            offsetX.animateTo(
                                0f,
                                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 500f)
                            )
                        }
                        launch {
                            offsetY.animateTo(
                                0f,
                                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 500f)
                            )
                        }

                        if (showSpeedHud) {
                            kotlinx.coroutines.delay(600L)
                            hudAlpha.animateTo(0f, animationSpec = androidx.compose.animation.core.tween(durationMillis = 250))
                            showSpeedHud = false
                            hudAlpha.snapTo(1f)
                            isDraggingHorizontal = false
                        } else {
                            isDraggingHorizontal = false
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // 1. Ghost Anchor at resting position when dragging
        if (isDraggingHorizontal || isDraggingVerticalUp || isDraggingVerticalDown) {
            Box(
                modifier = Modifier
                    .size(discSize)
                    .clip(CircleShape)
                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
            )
        }

        // 2. Elastic Luminous Tether & Elevated Speed Pips Canvas (Horizontal)
        if ((isDraggingHorizontal || showSpeedHud) && abs(offsetX.value) > 10f && horizontalActionId == "default") {
            Canvas(modifier = Modifier.fillMaxSize().graphicsLayer { alpha = hudAlpha.value }) {
                val start = Offset(size.width / 2f, size.height / 2f)
                val end = Offset(start.x + offsetX.value, start.y)

                // Elastic connecting tether line along thumb path
                val travelRatio = (abs(offsetX.value) / 170.dp.toPx()).coerceIn(0f, 1f)
                val lineAlpha = (0.75f - travelRatio * 0.35f).coerceIn(0.2f, 0.8f)
                val strokeWidth = (3.dp.toPx() - travelRatio * 1.5.dp.toPx()).coerceAtLeast(1.dp.toPx())

                drawLine(
                    color = accentColor.copy(alpha = lineAlpha),
                    start = start,
                    end = end,
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )

                // Elevated Notch Ticks & Circles rising ABOVE the thumb drag line
                val isPullLeft = offsetX.value < 0f
                val tickHeight = 22.dp.toPx()
                val speedLabels = listOf("0.5x", "1.0x", "1.25x", "1.5x", "2.0x")

                val textPaintNormal = android.graphics.Paint().apply {
                    color = android.graphics.Color.WHITE
                    textSize = with(density) { 9.sp.toPx() }
                    textAlign = android.graphics.Paint.Align.CENTER
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                    isAntiAlias = true
                }
                val textPaintActive = android.graphics.Paint().apply {
                    color = accentColor.toArgb()
                    textSize = with(density) { 10.5.sp.toPx() }
                    textAlign = android.graphics.Paint.Align.CENTER
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                    isAntiAlias = true
                }

                notchDistancesDp.forEachIndexed { idx, dpVal ->
                    val notchX = if (isPullLeft) start.x - dpVal.dp.toPx() else start.x + dpVal.dp.toPx()
                    val isPast = abs(offsetX.value) >= dpVal.dp.toPx() - 10f

                    // Vertical guide tick rising UP from the thumb slide path
                    drawLine(
                        color = if (isPast) accentColor else Color.White.copy(alpha = 0.35f),
                        start = Offset(notchX, start.y),
                        end = Offset(notchX, start.y - tickHeight),
                        strokeWidth = if (isPast) 2.dp.toPx() else 1.25.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    // Elevated notch circle at top of tick
                    drawCircle(
                        color = if (isPast) accentColor else Color.White.copy(alpha = 0.50f),
                        radius = if (isPast) 4.dp.toPx() else 2.5.dp.toPx(),
                        center = Offset(notchX, start.y - tickHeight)
                    )

                    // Text label floating above tick
                    val paint = if (isPast) textPaintActive else textPaintNormal
                    drawContext.canvas.nativeCanvas.drawText(
                        speedLabels[idx],
                        notchX,
                        start.y - tickHeight - with(density) { 6.dp.toPx() },
                        paint
                    )
                }
            }
        }

        // 3. Vertical Upward Guide Line Canvas
        if (isDraggingVerticalUp && abs(offsetY.value) > 10f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val start = Offset(size.width / 2f, size.height / 2f)
                val end = Offset(start.x, start.y + offsetY.value)
                drawLine(
                    color = if (verticalUpLatched) accentColor else Color.White.copy(alpha = 0.50f),
                    start = start,
                    end = end,
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // 4. Vertical Downward Guide Line Canvas
        if (isDraggingVerticalDown && abs(offsetY.value) > 10f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val start = Offset(size.width / 2f, size.height / 2f)
                val end = Offset(start.x, start.y + offsetY.value)
                drawLine(
                    color = if (verticalDownLatched) accentColor else Color.White.copy(alpha = 0.50f),
                    start = start,
                    end = end,
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // 5. Physical Traveling Button Disc
        val isGesturing = isDraggingHorizontal || showSpeedHud || verticalUpLatched || verticalDownLatched
        val resolvedShape = superMetrics.resolvedShape
        val resolvedCornerRadiusDp = superMetrics.resolvedCornerRadiusDp
        val effectivePillSpec = pillSpec?.copy(
            heightDp = effectiveDiscDp,
            widthDp = effectiveDiscDp,
            paddingHDp = 0f,
            paddingVDp = 0f,
            shape = resolvedShape,
            cornerRadiusDp = resolvedCornerRadiusDp
        )

        val discBorderColor = when {
            verticalUpLatched || verticalDownLatched -> accentColor
            isDraggingHorizontal || showSpeedHud -> accentColor.copy(alpha = 0.85f)
            isGlass -> pillBorder
            else -> Color.Transparent
        }

        val discBackground = when {
            verticalUpLatched || verticalDownLatched -> accentColor.copy(alpha = 0.30f)
            isDraggingHorizontal || showSpeedHud -> accentColor.copy(alpha = 0.20f)
            isGlass -> pillBg
            else -> Color.Transparent
        }

        val discContent: @Composable () -> Unit = {
            if ((isDraggingHorizontal || showSpeedHud) && abs(offsetX.value) > 18f && horizontalActionId == "default") {
                BasicText(
                    text = "${activeSpeedTier}x",
                    style = TextStyle(
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            } else if (verticalUpLatched) {
                val rotateRes = com.freedom.player.core.ui.settings.StudioIconVariants.resolveDrawable(
                    com.freedom.player.core.data.StudioToken("rotate"),
                    iconSet,
                    R.drawable.ic_m3_rotate
                )
                Image(
                    painter = painterResource(rotateRes),
                    contentDescription = "Swipe Up",
                    colorFilter = ColorFilter.tint(accentColor),
                    modifier = Modifier.size(iconSize)
                )
            } else if (verticalDownLatched) {
                val pipRes = com.freedom.player.core.ui.settings.StudioIconVariants.resolveDrawable(
                    com.freedom.player.core.data.StudioToken("pip"),
                    iconSet,
                    R.drawable.ic_m3_pip
                )
                Image(
                    painter = painterResource(pipRes),
                    contentDescription = "Swipe Down",
                    colorFilter = ColorFilter.tint(accentColor),
                    modifier = Modifier.size(iconSize)
                )
            } else {
                val isHandDrawn = iconVariant == "reticle" || iconVariant == "canvas"
                if (isHandDrawn) {
                    val stroke = when (iconWeight?.lowercase()) {
                        "thin" -> 1.4f
                        "light" -> 1.8f
                        "bold" -> 3.2f
                        "fill" -> 3.8f
                        else -> 2.4f
                    }
                    SuperButtonReticleIcon(
                        color = Color.White,
                        thickness = stroke,
                        iconSize = iconSize
                    )
                } else {
                    val resId = com.freedom.player.core.ui.settings.StudioIconVariants.resolveDrawable(
                        com.freedom.player.core.data.StudioToken(
                            id = "super_button",
                            iconVariant = iconVariant,
                            iconWeight = iconWeight
                        ),
                        iconSet
                    )
                    Image(
                        painter = painterResource(id = resId),
                        contentDescription = "Super Button",
                        colorFilter = ColorFilter.tint(Color.White),
                        modifier = Modifier.size(iconSize)
                    )
                }
            }
        }

        if (effectivePillSpec != null && !isGesturing) {
            Box(
                modifier = Modifier.graphicsLayer {
                    translationX = offsetX.value
                    translationY = offsetY.value
                },
                contentAlignment = Alignment.Center
            ) {
                FreedomPill(
                    spec = effectivePillSpec,
                    hasPill = isGlass,
                    isActive = false
                ) {
                    Box(
                        modifier = Modifier.size(iconSize),
                        contentAlignment = Alignment.Center
                    ) {
                        discContent()
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = offsetX.value
                        translationY = offsetY.value
                    }
                    .size(if (isGlass || isGesturing) effectiveDiscDp.dp else buttonSize)
                    .clip(CircleShape)
                    .background(discBackground)
                    .border(if (isGlass || isGesturing) 0.75.dp else 0.dp, discBorderColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                discContent()
            }
        }
    }
}
