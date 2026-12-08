package com.freedom.player.core.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.max

/**
 * Global standard minimum interactive touch bound (48x48 dp) mandated by WCAG 2.5.5 and Android Accessibility.
 */
val MinimumTouchTargetSize: Dp = 48.dp

/**
 * Enforces a minimum interactive touch target (default 48x48 dp) while preserving
 * the visual bounds and alignment of compact icons, toggles, chips, and stepper buttons.
 */
fun Modifier.touchTarget(
    minWidth: Dp = MinimumTouchTargetSize,
    minHeight: Dp = MinimumTouchTargetSize
): Modifier = this.layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val width = max(placeable.width, minWidth.roundToPx())
    val height = max(placeable.height, minHeight.roundToPx())
    layout(width, height) {
        val x = (width - placeable.width) / 2
        val y = (height - placeable.height) / 2
        placeable.place(x, y)
    }
}
