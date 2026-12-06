package com.freedom.player.core.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.freedom.player.core.data.StudioAlignment

/**
 * Smooth edge fade modifier using GPU offscreen alpha gradient mask.
 * Produces the sleek edge fade seen in YouTube and modern media player titles.
 * Only engages the gradient alpha mask when [enabled] returns true (i.e. when
 * text actually overflows its container, barrier wall, or stopper).
 */
fun Modifier.edgeFade(
    alignment: String = StudioAlignment.LEFT,
    fadeWidthDp: Dp = 24.dp,
    enabled: () -> Boolean = { true }
): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        if (!enabled()) return@drawWithContent
        val fadeWidth = fadeWidthDp.toPx()
        if (size.width > fadeWidth * 1.5f) {
            val brush = when (alignment) {
                StudioAlignment.RIGHT -> Brush.horizontalGradient(
                    0.0f to Color.Transparent,
                    (fadeWidth / size.width).coerceIn(0f, 1f) to Color.Black,
                    1.0f to Color.Black
                )
                StudioAlignment.CENTER -> Brush.horizontalGradient(
                    0.0f to Color.Transparent,
                    (fadeWidth / size.width).coerceIn(0f, 0.45f) to Color.Black,
                    ((size.width - fadeWidth) / size.width).coerceIn(0.55f, 1f) to Color.Black,
                    1.0f to Color.Transparent
                )
                else -> Brush.horizontalGradient(
                    0.0f to Color.Black,
                    ((size.width - fadeWidth) / size.width).coerceIn(0f, 1f) to Color.Black,
                    1.0f to Color.Transparent
                )
            }
            drawRect(brush = brush, blendMode = BlendMode.DstIn)
        }
    }

/**
 * Formats a clean user-facing title for cards and rows by removing bracketed metadata tags
 * (e.g. [1080p], [BluRay], [YTS.AM]), release group tags, and years while leaving the original name/path intact.
 */
fun cleanDisplayTitle(name: String): String {
    // 1. Remove bracketed release / quality / codec tags like [1080p], [BluRay], [YTS.AM]
    var cleaned = name.replace(Regex("""\[[^\]]*\]"""), "")
    // 2. Remove 4-digit year tags like (2017) or (1998)
    cleaned = cleaned.replace(Regex("""\((?:19|20)\d{2}\)"""), "")
    // 3. Remove common trailing resolution/codec words if dangling
    cleaned = cleaned.replace(Regex("""(?i)\b(1080p|720p|480p|2160p|4k|bluray|brrip|web-?dl|webrip|dvdrip|x264|x265|hevc|yify|yts)\b"""), "")
    // 4. Normalize multiple spaces or dangling dashes
    cleaned = cleaned.replace(Regex("""\s+"""), " ").trim()
    cleaned = cleaned.trimEnd('-', '—', '–', ':').trim()
    return if (cleaned.isNotBlank()) cleaned else name
}

fun Modifier.edgeFade(
    alignment: String = StudioAlignment.LEFT,
    fadeWidthDp: Dp = 24.dp,
    enabled: Boolean
): Modifier = if (!enabled) this else edgeFade(alignment, fadeWidthDp, enabled = { true })
