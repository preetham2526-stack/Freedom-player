package com.freedom.player.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The vertical volume/brightness swipe indicator — a bottom-anchored fill inside a track,
 * matching mockup.html's `.slider-container`/`.slider-fill` (landscape: square corners,
 * 1.5dp white border, bg alpha 0.4, no on-bar label — a separate center icon+number is
 * shown instead) and portrait.html's `.v-slider`/`.v-slider-fill` (rounded, no border, bg
 * alpha 0.5, WITH a percentage label riding directly above the fill, no separate center
 * overlay). [label], when given, is placed above the fill inside the same bottom-packed
 * column — as the fill grows the whole label+fill group rises together, matching the
 * CSS's flex `justify-content: flex-end` behavior (label and fill are sibling flex items,
 * both anchored to the track's bottom).
 */
@Composable
fun VerticalSliderBar(
    fraction: Float,
    fillColor: Color,
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    borderWidth: Dp = 0.dp,
    borderColor: Color = Color.White.copy(alpha = 0.15f),
    backgroundAlpha: Float = 0.4f,
    label: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = modifier
            .then(if (borderWidth > 0.dp) Modifier.border(borderWidth, borderColor, shape) else Modifier)
            .background(Color.Black.copy(alpha = backgroundAlpha), shape),
        verticalArrangement = Arrangement.Bottom,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        label?.invoke()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(fraction.coerceIn(0f, 1f))
                .background(fillColor, shape)
        )
    }
}
