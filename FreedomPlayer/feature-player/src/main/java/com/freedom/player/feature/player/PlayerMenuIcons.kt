package com.freedom.player.feature.player

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.freedom.player.core.network.fcast.*
import com.freedom.player.core.ui.components.*


@Composable
fun SpeedGaugeIcon(color: Color = Color.White, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val stroke = 2.dp.toPx()
        val w = this.size.width
        val h = this.size.height
        // Gauge Arc
        drawArc(
            color = color,
            startAngle = 145f,
            sweepAngle = 250f,
            useCenter = false,
            topLeft = Offset(w * 0.1f, h * 0.1f),
            size = Size(w * 0.8f, h * 0.8f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        // Needle pointing up-right
        drawLine(
            color = color,
            start = Offset(w * 0.5f, h * 0.55f),
            end = Offset(w * 0.72f, h * 0.32f),
            strokeWidth = stroke * 1.1f,
            cap = StrokeCap.Round
        )
    }
}


@Composable
fun LoopArrowsIcon(color: Color = Color.White, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val stroke = 1.8.dp.toPx()
        val w = this.size.width
        val h = this.size.height
        // Top arrow right
        val path1 = Path().apply {
            moveTo(w * 0.25f, h * 0.4f)
            lineTo(w * 0.75f, h * 0.4f)
            lineTo(w * 0.62f, h * 0.25f)
        }
        drawPath(path1, color, style = Stroke(stroke, cap = StrokeCap.Round))
        // Bottom arrow left
        val path2 = Path().apply {
            moveTo(w * 0.75f, h * 0.65f)
            lineTo(w * 0.25f, h * 0.65f)
            lineTo(w * 0.38f, h * 0.80f)
        }
        drawPath(path2, color, style = Stroke(stroke, cap = StrokeCap.Round))
    }
}


@Composable
fun SleepMoonIcon(color: Color = Color.White, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val moonPath = Path().apply {
            moveTo(w * 0.6f, h * 0.15f)
            cubicTo(w * 0.25f, h * 0.25f, w * 0.25f, h * 0.75f, w * 0.65f, h * 0.85f)
            cubicTo(w * 0.42f, h * 0.70f, w * 0.42f, h * 0.30f, w * 0.6f, h * 0.15f)
            close()
        }
        drawPath(moonPath, color)
    }
}


@Composable
fun AspectRatioIcon(color: Color = Color.White, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val stroke = 1.8.dp.toPx()
        val w = this.size.width
        val h = this.size.height
        // Outer rect
        drawRoundRect(
            color = color.copy(alpha = 0.4f),
            topLeft = Offset(w * 0.15f, h * 0.22f),
            size = Size(w * 0.7f, h * 0.56f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()),
            style = Stroke(stroke * 0.75f)
        )
        // Corner brackets
        drawLine(color, Offset(w * 0.15f, h * 0.38f), Offset(w * 0.15f, h * 0.22f), stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.15f, h * 0.22f), Offset(w * 0.32f, h * 0.22f), stroke, StrokeCap.Round)

        drawLine(color, Offset(w * 0.85f, h * 0.62f), Offset(w * 0.85f, h * 0.78f), stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.85f, h * 0.78f), Offset(w * 0.68f, h * 0.78f), stroke, StrokeCap.Round)
    }
}


@Composable
fun EqualizerSlidersIcon(color: Color = Color.White, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val stroke = 1.8.dp.toPx()
        val w = this.size.width
        val h = this.size.height

        // 3 Vertical stems
        drawLine(color.copy(alpha = 0.45f), Offset(w * 0.25f, h * 0.15f), Offset(w * 0.25f, h * 0.85f), stroke, StrokeCap.Round)
        drawLine(color.copy(alpha = 0.45f), Offset(w * 0.50f, h * 0.15f), Offset(w * 0.50f, h * 0.85f), stroke, StrokeCap.Round)
        drawLine(color.copy(alpha = 0.45f), Offset(w * 0.75f, h * 0.15f), Offset(w * 0.75f, h * 0.85f), stroke, StrokeCap.Round)

        // 3 Slider nodes
        drawCircle(color, radius = stroke * 1.5f, center = Offset(w * 0.25f, h * 0.40f))
        drawCircle(color, radius = stroke * 1.5f, center = Offset(w * 0.50f, h * 0.65f))
        drawCircle(color, radius = stroke * 1.5f, center = Offset(w * 0.75f, h * 0.30f))
    }
}


@Composable
fun InterfaceGridIcon(color: Color = Color.White, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val stroke = 1.8.dp.toPx()
        val w = this.size.width
        val h = this.size.height
        drawRoundRect(color, Offset(w * 0.15f, h * 0.15f), Size(w * 0.3f, h * 0.3f), androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()), Stroke(stroke))
        drawRoundRect(color, Offset(w * 0.55f, h * 0.15f), Size(w * 0.3f, h * 0.3f), androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()), Stroke(stroke))
        drawRoundRect(color, Offset(w * 0.15f, h * 0.55f), Size(w * 0.3f, h * 0.3f), androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()), Stroke(stroke))
        drawRoundRect(color, Offset(w * 0.55f, h * 0.55f), Size(w * 0.3f, h * 0.3f), androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()), Stroke(stroke))
    }
}


@Composable
fun ScreenRotateIcon(color: Color = Color.White, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val stroke = 1.8.dp.toPx()
        val w = this.size.width
        val h = this.size.height
        // Tilted phone rectangle
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.22f, h * 0.22f),
            size = Size(w * 0.56f, h * 0.56f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()),
            style = Stroke(stroke)
        )
        // Curved rotation arrow
        drawArc(
            color = color,
            startAngle = 200f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = Offset(w * 0.08f, h * 0.08f),
            size = Size(w * 0.84f, h * 0.84f),
            style = Stroke(stroke, cap = StrokeCap.Round)
        )
    }
}


@Composable
fun AudioWaveIcon(color: Color = Color.White, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val stroke = 2.dp.toPx()
        val w = this.size.width
        val h = this.size.height
        drawLine(color, Offset(w * 0.20f, h * 0.38f), Offset(w * 0.20f, h * 0.62f), stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.38f, h * 0.22f), Offset(w * 0.38f, h * 0.78f), stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.56f, h * 0.12f), Offset(w * 0.56f, h * 0.88f), stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.74f, h * 0.30f), Offset(w * 0.74f, h * 0.70f), stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.90f, h * 0.44f), Offset(w * 0.90f, h * 0.56f), stroke, StrokeCap.Round)
    }
}


@Composable
fun ClosedCaptionsIcon(color: Color = Color.White, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val stroke = 1.8.dp.toPx()
        val w = this.size.width
        val h = this.size.height
        // Box
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.12f, h * 0.20f),
            size = Size(w * 0.76f, h * 0.60f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()),
            style = Stroke(stroke)
        )
        // C 1
        drawArc(
            color = color,
            startAngle = 45f,
            sweepAngle = 270f,
            useCenter = false,
            topLeft = Offset(w * 0.25f, h * 0.35f),
            size = Size(w * 0.20f, h * 0.30f),
            style = Stroke(stroke * 0.9f, cap = StrokeCap.Round)
        )
        // C 2
        drawArc(
            color = color,
            startAngle = 45f,
            sweepAngle = 270f,
            useCenter = false,
            topLeft = Offset(w * 0.55f, h * 0.35f),
            size = Size(w * 0.20f, h * 0.30f),
            style = Stroke(stroke * 0.9f, cap = StrokeCap.Round)
        )
    }
}


@Composable
fun BackgroundAudioMiniIcon(color: Color = Color.White, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val stroke = 1.8.dp.toPx()
        val w = this.size.width
        val h = this.size.height
        // Headband arc
        drawArc(
            color = color,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.20f, h * 0.20f),
            size = Size(w * 0.60f, h * 0.50f),
            style = Stroke(stroke, cap = StrokeCap.Round)
        )
        // Left & right ear cups
        drawRoundRect(color, Offset(w * 0.15f, h * 0.45f), Size(w * 0.16f, h * 0.35f), androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()))
        drawRoundRect(color, Offset(w * 0.69f, h * 0.45f), Size(w * 0.16f, h * 0.35f), androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()))
    }
}


@Composable
fun CastTvIcon(color: Color = Color.White, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val stroke = 1.8.dp.toPx()
        val w = this.size.width
        val h = this.size.height
        // TV frame outline with missing bottom-left corner for cast wave
        val tvPath = Path().apply {
            moveTo(w * 0.45f, h * 0.80f)
            lineTo(w * 0.85f, h * 0.80f)
            lineTo(w * 0.85f, h * 0.20f)
            lineTo(w * 0.15f, h * 0.20f)
            lineTo(w * 0.15f, h * 0.55f)
        }
        drawPath(tvPath, color, style = Stroke(stroke, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        // Wi-Fi wave arcs
        drawCircle(color, radius = stroke * 0.8f, center = Offset(w * 0.18f, h * 0.78f))
        drawArc(
            color = color,
            startAngle = 270f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(w * 0.08f, h * 0.62f),
            size = Size(w * 0.32f, h * 0.32f),
            style = Stroke(stroke, cap = StrokeCap.Round)
        )
        drawArc(
            color = color,
            startAngle = 270f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(w * 0.04f, h * 0.46f),
            size = Size(w * 0.50f, h * 0.50f),
            style = Stroke(stroke, cap = StrokeCap.Round)
        )
    }
}


@Composable
fun InfoCircleIcon(color: Color = Color.White, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val stroke = 1.8.dp.toPx()
        val w = this.size.width
        val h = this.size.height
        drawCircle(color, radius = w * 0.42f, center = Offset(w / 2f, h / 2f), style = Stroke(stroke))
        drawCircle(color, radius = stroke * 0.75f, center = Offset(w / 2f, h * 0.32f))
        drawLine(color, Offset(w / 2f, h * 0.46f), Offset(w / 2f, h * 0.72f), stroke, StrokeCap.Round)
    }
}


@Composable
fun ShareNodesIcon(color: Color = Color.White, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val stroke = 1.8.dp.toPx()
        val w = this.size.width
        val h = this.size.height
        val c1 = Offset(w * 0.25f, h * 0.50f)
        val c2 = Offset(w * 0.75f, h * 0.25f)
        val c3 = Offset(w * 0.75f, h * 0.75f)

        drawLine(color.copy(alpha = 0.6f), c1, c2, stroke)
        drawLine(color.copy(alpha = 0.6f), c1, c3, stroke)

        drawCircle(color, radius = stroke * 1.5f, center = c1)
        drawCircle(color, radius = stroke * 1.5f, center = c2)
        drawCircle(color, radius = stroke * 1.5f, center = c3)
    }
}


@Composable
fun SettingsGearIcon(color: Color = Color.White, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val stroke = 1.8.dp.toPx()
        val w = this.size.width
        val h = this.size.height
        // Center circle
        drawCircle(color, radius = w * 0.20f, center = Offset(w / 2f, h / 2f), style = Stroke(stroke))
        // 6 Gear teeth
        for (i in 0 until 6) {
            val angle = Math.toRadians((i * 60).toDouble())
            val startX = (w / 2f + Math.cos(angle) * (w * 0.25f)).toFloat()
            val startY = (h / 2f + Math.sin(angle) * (h * 0.25f)).toFloat()
            val endX = (w / 2f + Math.cos(angle) * (w * 0.42f)).toFloat()
            val endY = (h / 2f + Math.sin(angle) * (h * 0.42f)).toFloat()
            drawLine(color, Offset(startX, startY), Offset(endX, endY), stroke * 1.4f, StrokeCap.Round)
        }
    }
}


@Composable
fun HardwareChipIcon(color: Color = Color.White, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val stroke = 1.8.dp.toPx()
        val w = this.size.width
        val h = this.size.height
        // Center chip square
        drawRoundRect(color, Offset(w * 0.25f, h * 0.25f), Size(w * 0.50f, h * 0.50f), androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()), style = Stroke(stroke))
        // Top and bottom pins
        for (i in 0 until 3) {
            val x = w * (0.35f + i * 0.15f)
            drawLine(color, Offset(x, h * 0.10f), Offset(x, h * 0.25f), stroke * 0.9f, StrokeCap.Round)
            drawLine(color, Offset(x, h * 0.75f), Offset(x, h * 0.90f), stroke * 0.9f, StrokeCap.Round)
            // Left and right pins
            val y = h * (0.35f + i * 0.15f)
            drawLine(color, Offset(w * 0.10f, y), Offset(w * 0.25f, y), stroke * 0.9f, StrokeCap.Round)
            drawLine(color, Offset(w * 0.75f, y), Offset(w * 0.90f, y), stroke * 0.9f, StrokeCap.Round)
        }
    }
}


@Composable
fun BookmarkRibbonIcon(color: Color = Color.White, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val stroke = 1.8.dp.toPx()
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.25f, h * 0.15f)
            lineTo(w * 0.75f, h * 0.15f)
            lineTo(w * 0.75f, h * 0.85f)
            lineTo(w * 0.50f, h * 0.65f)
            lineTo(w * 0.25f, h * 0.85f)
            close()
        }
        drawPath(path, color, style = Stroke(stroke, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    }
}

