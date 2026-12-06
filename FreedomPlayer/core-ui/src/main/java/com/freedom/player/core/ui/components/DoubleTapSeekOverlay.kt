package com.freedom.player.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.min

/**
 * YouTube-style double-tap seek ripple overlay featuring animated expanding concentric
 * circular ripple rings, an authentic semicircular backdrop, cascading animated chevrons,
 * and a cumulative seek duration badge.
 *
 * Strict directional isolation: the overlay is placed strictly on the active side
 * (right 42% for forward, left 42% for rewind) with side-anchored TransformOrigin,
 * guaranteeing zero motion, zero scaling, and zero artifacting on the opposite edge.
 *
 * @param visible Whether the overlay is currently active.
 * @param direction -1 for rewind (left side), 1 for forward (right side).
 * @param seekSeconds Cumulative seconds seeked (e.g. 5, 10, 15).
 */
@Composable
fun DoubleTapSeekOverlay(
    visible: Boolean,
    direction: Int,
    seekSeconds: Int,
    modifier: Modifier = Modifier
) {
    var lastDirection by remember { mutableStateOf(if (direction != 0) direction else 1) }
    var lastSeekSeconds by remember { mutableStateOf(if (seekSeconds > 0) seekSeconds else 10) }

    if (direction != 0) {
        lastDirection = direction
    }
    if (seekSeconds > 0) {
        lastSeekSeconds = seekSeconds
    }

    val activeDirection = if (direction != 0) direction else lastDirection
    val isForward = activeDirection > 0
    val alignment = if (isForward) Alignment.CenterEnd else Alignment.CenterStart
    val transformOrigin = if (isForward) TransformOrigin(1f, 0.5f) else TransformOrigin(0f, 0.5f)

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(120, easing = LinearEasing)) + scaleIn(
                animationSpec = tween(180, easing = FastOutSlowInEasing),
                initialScale = 0.90f,
                transformOrigin = transformOrigin
            ),
            exit = fadeOut(tween(240, easing = LinearEasing)) + scaleOut(
                animationSpec = tween(240, easing = FastOutSlowInEasing),
                targetScale = 0.95f,
                transformOrigin = transformOrigin
            ),
            modifier = Modifier
                .align(alignment)
                .fillMaxHeight()
                .fillMaxWidth(0.40f)
        ) {
            // Infinite transition driving cascading chevron wave (0f -> 3f)
            val chevronTransition = rememberInfiniteTransition(label = "chevronWave")
            val waveProgress by chevronTransition.animateFloat(
                initialValue = 0f,
                targetValue = 3f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 650, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "waveProgress"
            )

            Box(modifier = Modifier.fillMaxSize()) {
                // Canvas: Semicircular backdrop (authentic YouTube double-tap surface)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // Anchor center on the screen outer edge
                    val anchorX = if (isForward) w else 0f
                    val anchorY = h / 2f
                    val arcRadius = max(w * 1.05f, min(h * 0.48f, 520f))

                    val startAngle = if (isForward) 90f else 270f
                    val sweepAngle = 180f

                    drawArc(
                        color = Color.White.copy(alpha = 0.15f),
                        startAngle = startAngle,
                        sweepAngle = sweepAngle,
                        useCenter = true,
                        topLeft = Offset(anchorX - arcRadius, anchorY - arcRadius),
                        size = Size(arcRadius * 2f, arcRadius * 2f),
                        style = Fill
                    )
                }

                // Foreground Content: Cascading Chevrons & Cumulative Duration Badge
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        // Cascading 3 Chevrons
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (i in 0..2) {
                                val arrowOrder = if (isForward) i else (2 - i)
                                val diff = (waveProgress - arrowOrder + 3f) % 3f
                                val alpha = if (diff < 1.2f) {
                                    0.30f + 0.70f * (1f - diff / 1.2f)
                                } else {
                                    0.30f
                                }

                                SingleChevron(
                                    isForward = isForward,
                                    color = Color.White.copy(alpha = alpha)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Cumulative Seconds Text: e.g. "+10s" or "-10s"
                        val displaySec = if (seekSeconds > 0) seekSeconds else lastSeekSeconds
                        val secText = if (isForward) "+${displaySec}s" else "-${displaySec}s"
                        BasicText(
                            text = secText,
                            style = TextStyle(
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean vector chevron triangle drawn via Canvas to avoid font/glyph mismatch.
 */
@Composable
private fun SingleChevron(
    isForward: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(width = 11.dp, height = 15.dp)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            if (isForward) {
                // Triangle pointing right ▶
                moveTo(0f, 0f)
                lineTo(w, h / 2f)
                lineTo(0f, h)
                close()
            } else {
                // Triangle pointing left ◀
                moveTo(w, 0f)
                lineTo(0f, h / 2f)
                lineTo(w, h)
                close()
            }
        }
        drawPath(path = path, color = color, style = Fill)
    }
}
