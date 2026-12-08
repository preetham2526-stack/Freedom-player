package com.freedom.player.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import com.freedom.player.core.ui.LocalFreedomColors
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.sin
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.ui.R

enum class SwipeHudType {
    VOLUME,
    BRIGHTNESS,
    SPEED
}

object SwipeOverlayStyles {
    const val VERTICAL_DEFAULT = "vertical_default"
    const val VERTICAL_MINIMAL = "vertical_minimal"
    const val CIRCULAR = "circular"
    const val MORPHE_VERTICAL = "morphe_vertical"
    const val VERTICAL_MONOCHROME = "vertical_monochrome"
    const val IOS_PILL = "ios_pill"
    const val M3_WAVY = "m3_wavy"
}

@Composable
fun SpeedIcon(
    color: Color = Color.White,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        BasicText(
            text = "▶▶",
            style = TextStyle(
                color = color,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black
            )
        )
    }
}

/**
 * Modern, dynamic gesture HUD supporting Volume, Brightness, and Playback Speed across styles:
 * Vertical Default, YouTube Morphe Vertical, YouTube Morphe Minimal, Vertical Monochrome,
 * Circular Ring Gauge, iOS Control Center Liquid Pill, and M3 Expressive Wavy.
 */
@Composable
fun SwipeGestureHud(
    isVisible: Boolean,
    type: SwipeHudType,
    fraction: Float,
    displayValue: String,
    style: String,
    modifier: Modifier = Modifier,
    containerMode: String = "default", // "default" | "studio_pill" | "frameless"
    pillSpec: PillSpec? = null
) {
    val animatedFraction by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "hud_fraction"
    )

    val colors = LocalFreedomColors.current
    val fillColor = when (type) {
        SwipeHudType.VOLUME -> colors.volumeColor
        SwipeHudType.BRIGHTNESS -> colors.brightnessColor
        SwipeHudType.SPEED -> Color(0xFF10B981) // Emerald Green
    }

    val useStudioPill = containerMode == "studio_pill" && pillSpec != null
    val isFrameless = containerMode == "frameless"
    val useTransparentContainer = useStudioPill || isFrameless

    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn(tween(140)) + scaleIn(tween(140), initialScale = 0.88f),
        exit = fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.92f),
        modifier = modifier
    ) {
        val innerContent: @Composable () -> Unit = {
            when (style) {
                SwipeOverlayStyles.VERTICAL_MINIMAL -> {
                    VerticalMinimalCapsuleHud(
                        type = type,
                        fraction = animatedFraction,
                        displayValue = displayValue,
                        fillColor = fillColor,
                        useTransparentContainer = useTransparentContainer
                    )
                }
                SwipeOverlayStyles.MORPHE_VERTICAL,
                "morphe_vertical_minimal" -> {
                    MorpheVerticalHud(
                        type = type,
                        fraction = animatedFraction,
                        displayValue = displayValue,
                        fillColor = fillColor,
                        useTransparentContainer = useTransparentContainer
                    )
                }
                SwipeOverlayStyles.VERTICAL_MONOCHROME -> {
                    VerticalMonochromeHud(
                        type = type,
                        fraction = animatedFraction,
                        displayValue = displayValue
                    )
                }
                SwipeOverlayStyles.CIRCULAR -> {
                    CircularRingGaugeHud(
                        type = type,
                        fraction = animatedFraction,
                        displayValue = displayValue,
                        fillColor = fillColor,
                        useTransparentContainer = useTransparentContainer
                    )
                }
                SwipeOverlayStyles.IOS_PILL -> {
                    IosLiquidPillHud(
                        type = type,
                        fraction = animatedFraction,
                        displayValue = displayValue,
                        fillColor = fillColor
                    )
                }
                SwipeOverlayStyles.M3_WAVY -> {
                    FlowVerticalWavyHud(
                        type = type,
                        fraction = animatedFraction,
                        displayValue = displayValue,
                        fillColor = fillColor,
                        useTransparentContainer = useTransparentContainer
                    )
                }
                else -> {
                    // VERTICAL_DEFAULT is drawn at edge via VerticalSliderBar + OsdPill
                }
            }
        }

        if (useStudioPill && pillSpec != null && style != SwipeOverlayStyles.IOS_PILL && style != SwipeOverlayStyles.VERTICAL_MONOCHROME) {
            FreedomPill(
                spec = pillSpec.copy(heightDp = null, widthDp = null, paddingHDp = 6f, paddingVDp = 6f),
                hasPill = true
            ) {
                innerContent()
            }
        } else {
            innerContent()
        }
    }
}

@Composable
private fun HudIcon(type: SwipeHudType, color: Color = Color.White, size: Dp = 18.dp) {
    when (type) {
        SwipeHudType.VOLUME -> VolumeIcon(color = color, size = size)
        SwipeHudType.BRIGHTNESS -> BrightnessIcon(color = color, size = size)
        SwipeHudType.SPEED -> SpeedIcon(color = color, size = size)
    }
}

/** NextPlayer-style standing capsule at the edge with Value (top) -> Vertical bar (mid) -> Icon (bottom) */
@Composable
private fun VerticalMinimalCapsuleHud(
    type: SwipeHudType,
    fraction: Float,
    displayValue: String,
    fillColor: Color,
    useTransparentContainer: Boolean = false
) {
    Column(
        modifier = Modifier
            .width(48.dp)
            .clip(RoundedCornerShape(22.dp))
            .then(
                if (useTransparentContainer) Modifier
                else Modifier
                    .background(Color(0xDB161616))
                    .border(0.5.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(22.dp))
            )
            .padding(horizontal = 6.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            BasicText(
                text = displayValue,
                style = TextStyle(
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .width(8.dp)
                .height(116.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.White.copy(alpha = 0.16f)),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(fraction)
                    .background(fillColor)
            )
        }
        HudIcon(type = type, color = Color.White, size = 16.dp)
    }
}

/**
 * Authentic tiered glyphs ripped directly from YouTube / Morphe base.apk.
 * Dynamically swaps vector icons based on the active gesture level (mute -> low -> normal -> high).
 */
@Composable
fun MorpheTieredIcon(
    type: SwipeHudType,
    fraction: Float,
    color: Color = Color.White,
    size: Dp = 20.dp,
    useSharp: Boolean = false,
    modifier: Modifier = Modifier
) {
    val resId = when (type) {
        SwipeHudType.VOLUME -> when {
            fraction <= 0.001f -> if (useSharp) R.drawable.morphe_ic_sc_volume_mute_sharp else R.drawable.morphe_ic_sc_volume_mute
            fraction < 0.25f -> if (useSharp) R.drawable.morphe_ic_sc_volume_low_sharp else R.drawable.morphe_ic_sc_volume_low
            fraction < 0.50f -> if (useSharp) R.drawable.morphe_ic_sc_volume_normal_sharp else R.drawable.morphe_ic_sc_volume_normal
            else -> if (useSharp) R.drawable.morphe_ic_sc_volume_high_sharp else R.drawable.morphe_ic_sc_volume_high
        }
        SwipeHudType.BRIGHTNESS -> when {
            fraction < 0.25f -> if (useSharp) R.drawable.morphe_ic_sc_brightness_low_sharp else R.drawable.morphe_ic_sc_brightness_low
            fraction < 0.50f -> if (useSharp) R.drawable.morphe_ic_sc_brightness_medium_sharp else R.drawable.morphe_ic_sc_brightness_medium
            fraction < 0.75f -> if (useSharp) R.drawable.morphe_ic_sc_brightness_high_sharp else R.drawable.morphe_ic_sc_brightness_high
            else -> if (useSharp) R.drawable.morphe_ic_sc_brightness_full_sharp else R.drawable.morphe_ic_sc_brightness_full
        }
        SwipeHudType.SPEED -> if (useSharp) R.drawable.morphe_ic_sc_speed_sharp else R.drawable.morphe_ic_sc_speed
    }

    Image(
        painter = painterResource(id = resId),
        contentDescription = null,
        colorFilter = ColorFilter.tint(color),
        modifier = modifier.size(size)
    )
}

/**
 * Authentic YouTube Morphe Edge Vertical Overlay.
 * 40dp-wide floating stadium pill (borderless, 55% black scrim) with authentic dynamic tiered glyph at top,
 * 3dp ultra-thin vertical liquid progress needle, and bold number label at bottom.
 */
@Composable
private fun MorpheVerticalHud(
    type: SwipeHudType,
    fraction: Float,
    displayValue: String,
    fillColor: Color,
    useTransparentContainer: Boolean = false
) {
    // In vertical mode, strip '%' to prevent crowding in 40dp capsule (matching upstream base.apk behavior)
    val formattedText = displayValue.replace("%", "").trim()

    Column(
        modifier = Modifier
            .width(40.dp)
            .height(150.dp)
            .clip(RoundedCornerShape(20.dp))
            .then(
                if (useTransparentContainer) Modifier else Modifier.background(Color.Black.copy(alpha = 0.55f))
            )
            .padding(horizontal = 4.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        MorpheTieredIcon(
            type = type,
            fraction = fraction,
            color = Color.White,
            size = 20.dp
        )
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(66.dp)
                .clip(RoundedCornerShape(1.5.dp))
                .background(Color(0x80D3D3D3)),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(fraction.coerceIn(0f, 1f))
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(fillColor)
            )
        }
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            BasicText(
                text = formattedText,
                style = TextStyle(
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
    }
}

/**
 * Compact YouTube Morphe Minimal Vertical Variant.
 * Sleek 40dp borderless dark stadium pill with dynamic tiered icon and number (trackless).
 */
@Composable
private fun MorpheVerticalMinimalHud(
    type: SwipeHudType,
    fraction: Float,
    displayValue: String,
    useTransparentContainer: Boolean = false
) {
    val formattedText = displayValue.replace("%", "").trim()

    Column(
        modifier = Modifier
            .width(40.dp)
            .height(72.dp)
            .clip(RoundedCornerShape(20.dp))
            .then(
                if (useTransparentContainer) Modifier else Modifier.background(Color.Black.copy(alpha = 0.55f))
            )
            .padding(horizontal = 4.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        MorpheTieredIcon(
            type = type,
            fraction = fraction,
            color = Color.White,
            size = 20.dp
        )
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            BasicText(
                text = formattedText,
                style = TextStyle(
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
    }
}

/**
 * Modified Vertical Minimal: Completely removed capsule, background & border.
 * Dull monochrome white color scheme for uncolored minimalist floating display.
 */
@Composable
private fun VerticalMonochromeHud(
    type: SwipeHudType,
    fraction: Float,
    displayValue: String
) {
    val dullWhite = Color(0xCCFFFFFF)
    val trackWhite = Color(0x33FFFFFF)
    Column(
        modifier = Modifier
            .width(36.dp)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            BasicText(
                text = displayValue,
                style = TextStyle(
                    color = dullWhite,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            )
        }
        Box(
            modifier = Modifier
                .width(5.dp)
                .height(116.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(trackWhite),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(fraction)
                    .clip(RoundedCornerShape(3.dp))
                    .background(dullWhite)
            )
        }
        HudIcon(type = type, color = dullWhite, size = 16.dp)
    }
}

/** Flow & Morphe large circular ring gauge in the screen center */
@Composable
private fun CircularRingGaugeHud(
    type: SwipeHudType,
    fraction: Float,
    displayValue: String,
    fillColor: Color,
    useTransparentContainer: Boolean = false
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .then(
                if (useTransparentContainer) Modifier
                else Modifier
                    .background(Color(0xDB161616))
                    .border(0.5.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(24.dp))
            )
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(86.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 6.dp.toPx()
                val diameter = size.minDimension - strokeWidth
                val topLeft = Offset(strokeWidth / 2, strokeWidth / 2)
                val arcSize = Size(diameter, diameter)

                // Track
                drawArc(
                    color = Color.White.copy(alpha = 0.16f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth)
                )

                // Progress
                drawArc(
                    color = fillColor,
                    startAngle = -90f,
                    sweepAngle = fraction * 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                HudIcon(type = type, color = Color.White, size = 22.dp)
            }
        }
        Spacer(Modifier.height(8.dp))
        BasicText(
            text = displayValue,
            style = TextStyle(
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        )
    }
}

/**
 * iOS Control Center Liquid Pill:
 * 32dp x 142dp rounded squircle whose entire interior fills bottom-to-top with [fillColor],
 * with a dynamic tiered icon anchored at the bottom and crisp percentage at the top.
 */
@Composable
private fun IosLiquidPillHud(
    type: SwipeHudType,
    fraction: Float,
    displayValue: String,
    fillColor: Color
) {
    val formattedText = displayValue.replace("%", "").trim()
    val clamped = fraction.coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .width(32.dp)
            .height(142.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(Color(0xBF1C1C1E))
            .border(0.5.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(15.dp))
    ) {
        // Liquid bottom-up fill
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(clamped)
                .background(fillColor.copy(alpha = 0.90f))
        )
        // Value label at top
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            BasicText(
                text = formattedText,
                style = TextStyle(
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
        // Dynamic icon anchored at bottom inside pill
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            MorpheTieredIcon(
                type = type,
                fraction = clamped,
                color = if (clamped > 0.22f) Color(0xFF111111) else Color.White,
                size = 18.dp
            )
        }
    }
}

/**
 * Compact Flow-style VerticalLevelHud:
 * 40dp wide rounded surface (~156dp total height), value at top, 96dp vertical M3 Expressive wavy indicator
 * (3dp rounded-cap wave, 26dp wavelength, 2dp amplitude, end stop-dot, no handle bar),
 * and 18dp dynamic tiered icon at bottom.
 */
@Composable
private fun FlowVerticalWavyHud(
    type: SwipeHudType,
    fraction: Float,
    displayValue: String,
    fillColor: Color,
    useTransparentContainer: Boolean = false
) {
    val clamped = fraction.coerceIn(0f, 1f)
    val transition = rememberInfiniteTransition(label = "flowWavyTransition")
    val wavyPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "flowWavyPhase"
    )

    Column(
        modifier = Modifier
            .width(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .then(
                if (useTransparentContainer) Modifier
                else Modifier.background(Color(0xCC121212))
            )
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BasicText(
            text = displayValue,
            style = TextStyle(
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
        Box(
            modifier = Modifier.size(width = 22.dp, height = 96.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val centerX = size.width / 2f
                val h = size.height
                val strokeW = 3.dp.toPx()
                val gapPx = 3.dp.toPx()
                val activeTopY = h * (1f - clamped)

                // Inactive straight track above active level
                val trackEndY = (activeTopY - gapPx).coerceAtLeast(0f)
                if (trackEndY > 1f && clamped < 0.99f) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.24f),
                        start = Offset(centerX, 0f),
                        end = Offset(centerX, trackEndY),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                    // M3 Expressive stop indicator dot at top of track
                    drawCircle(
                        color = fillColor,
                        radius = strokeW / 2f,
                        center = Offset(centerX, strokeW / 2f)
                    )
                }

                // Active wavy progress from bottom (h) up to activeTopY
                if (h - activeTopY > 1f) {
                    val wavelengthPx = 26.dp.toPx()
                    val amplitudePx = 2.dp.toPx()
                    val path = Path()
                    var yCursor = h
                    while (yCursor >= activeTopY) {
                        val angle = ((h - yCursor) / wavelengthPx) * (2f * PI.toFloat()) - wavyPhase
                        val px = centerX + sin(angle) * amplitudePx
                        if (yCursor == h) path.moveTo(px, h) else path.lineTo(px, yCursor)
                        yCursor -= 2f
                    }
                    val endAngle = ((h - activeTopY) / wavelengthPx) * (2f * PI.toFloat()) - wavyPhase
                    path.lineTo(centerX + sin(endAngle) * amplitudePx, activeTopY)
                    drawPath(
                        path = path,
                        color = fillColor,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                }
            }
        }
        MorpheTieredIcon(
            type = type,
            fraction = clamped,
            color = Color.White,
            size = 18.dp
        )
    }
}

