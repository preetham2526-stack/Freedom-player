package com.freedom.player.feature.player

import com.freedom.player.core.ui.components.touchTarget

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.ui.LocalFreedomColors


@Composable
internal fun SectionHeader(title: String) {
    BasicText(
        text = title,
        style = TextStyle(color = Color.White.copy(alpha = 0.5f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    )
}


@Composable
internal fun CheckboxRow(
    text: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .touchTarget(minHeight = 48.dp)
            .clip(RoundedCornerShape(4.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val colors = LocalFreedomColors.current
        Box(
            modifier = Modifier
                .size(18.dp)
                .background(if (checked) colors.playerAccent else Color.Transparent, RoundedCornerShape(3.dp))
                .border(1.5.dp, if (checked) colors.playerAccent else Color.White.copy(alpha = 0.6f), RoundedCornerShape(3.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                BasicText("✓", style = TextStyle(color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold))
            }
        }
        BasicText(text, style = TextStyle(color = Color.White, fontSize = 13.5.sp))
    }
}


@Composable
internal fun SimpleSlider(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val colors = LocalFreedomColors.current
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val fraction = ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp)
            .pointerInput(range) {
                detectTapGestures { offset ->
                    val newFrac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    val newValue = range.start + newFrac * (range.endInclusive - range.start)
                    currentOnValueChange(newValue)
                }
            }
            .pointerInput(range) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val newFrac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    val newValue = range.start + newFrac * (range.endInclusive - range.start)
                    currentOnValueChange(newValue)
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val width = maxWidth
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(2.dp))
        )
        Box(
            modifier = Modifier
                .width(width * fraction)
                .height(3.dp)
                .background(colors.playerAccent, RoundedCornerShape(2.dp))
        )
        Box(
            modifier = Modifier
                .offset(x = (width * fraction) - 7.dp)
                .size(14.dp)
                .background(colors.playerAccent, CircleShape)
        )
    }
}


@Composable
internal fun SyncButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .touchTarget()
            .clip(RoundedCornerShape(6.dp))
            .background(Color.White.copy(alpha = 0.1f))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        BasicText(label, style = TextStyle(color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold))
    }
}


@Composable
internal fun WebSearchLink(label: String, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .touchTarget()
            .clip(RoundedCornerShape(4.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 3.dp)
    ) {
        BasicText("$label ↗", style = TextStyle(color = color, fontSize = 10.5.sp))
    }
}


@Composable
internal fun SubtitleMenuItem(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .touchTarget(minHeight = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(vertical = 8.dp, horizontal = 4.dp)
    ) {
        BasicText(
            text = label,
            style = TextStyle(
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Normal
            )
        )
    }
}


@Composable
internal fun SubtitleSpinner(
    color: Color = Color.White,
    size: Dp = 18.dp
) {
    val transition = rememberInfiniteTransition(label = "spin")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "angle"
    )
    Canvas(modifier = Modifier.size(size)) {
        drawArc(
            color = color,
            startAngle = angle,
            sweepAngle = 270f,
            useCenter = false,
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

