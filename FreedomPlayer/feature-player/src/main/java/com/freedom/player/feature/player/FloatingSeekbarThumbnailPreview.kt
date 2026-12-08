package com.freedom.player.feature.player

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.playback.MpvChapter
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Floating 16:9 Thumbnail Preview for Seekbar Scrubbing.
 *
 * Architecture calibrated 1:1 against official YouTube player:
 * - Exact 160dp x 90dp (16:9 widescreen) floating thumbnail card with 8dp rounded corners.
 * - 100% clean image frame: zero overlaid badges or pills on top of the thumbnail video canvas.
 * - Unified vertical info stack centered beneath the card:
 *     1. 160dp x 90dp video frame card with subtle 1dp border and drop shadow.
 *     2. Scrubbed timestamp ("01:05 / 05:32") in bold white text.
 *     3. Active chapter title (e.g. "Cooking") in clean secondary text.
 * - No downward caret triangle (authentic YouTube design).
 * - Clamps cleanly within container boundaries (8dp minimum screen margin).
 * - Backed by FrameThumbnailer's 1-second-bucketed LRU memory cache for 60/120fps scrubbing.
 */
@Composable
fun FloatingSeekbarThumbnailPreview(
    videoPath: String?,
    durationMs: Long,
    scrubFraction: Float,
    thumbXPx: Float,
    containerWidthPx: Float,
    chapters: List<MpvChapter> = emptyList(),
    floatAbove: Boolean = true,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val context = LocalContext.current

    val targetMs = (scrubFraction.coerceIn(0f, 1f) * durationMs.coerceAtLeast(0L)).toLong()
    val bucketedSec = targetMs / 1000L
    val bucketedMs = bucketedSec * 1000L

    // Fast synchronous check from LRU memory cache
    val cachedSync = remember(videoPath, bucketedMs) {
        FrameThumbnailer.getScrubberThumbnail(videoPath, bucketedMs)
    }

    // Persist current bitmap across drag boundaries so the box never flashes empty
    var currentBitmap by remember(videoPath) {
        mutableStateOf(cachedSync)
    }

    if (cachedSync != null && currentBitmap != cachedSync) {
        currentBitmap = cachedSync
    }

    // Asynchronous JIT extraction on cache miss with slight debounce to prevent cancellation storms
    LaunchedEffect(videoPath, bucketedSec) {
        if (videoPath.isNullOrBlank()) return@LaunchedEffect
        if (FrameThumbnailer.getScrubberThumbnail(videoPath, bucketedMs) != null) return@LaunchedEffect

        if (currentBitmap != null) {
            // 32ms debounce: skips extraction during high-speed continuous motion to avoid thrashing
            delay(32L)
        }

        val loaded = FrameThumbnailer.loadScrubberThumbnail(context, videoPath, bucketedMs)
        if (loaded != null && !loaded.isRecycled) {
            currentBitmap = loaded
        }
    }

    // Match current chapter by timestamp
    val matchingChapter = remember(chapters, targetMs) {
        chapters.lastOrNull { it.timeMs <= targetMs }
    }

    val cardWidthDp = 160.dp
    val cardHeightDp = 90.dp
    val cardWidthPx = with(density) { cardWidthDp.toPx() }
    val minXPx = with(density) { 8.dp.toPx() }
    val maxXPx = (containerWidthPx - cardWidthPx - minXPx).coerceAtLeast(minXPx)
    val clampedCardXPx = (thumbXPx - cardWidthPx / 2f).coerceIn(minXPx, maxXPx)

    val hasChapter = matchingChapter != null && matchingChapter.title.isNotBlank()
    val totalStackHeightDp = if (hasChapter) 128.dp else 112.dp
    val totalStackHeightPx = with(density) { totalStackHeightDp.toPx() }

    val targetYPx = if (floatAbove) {
        -totalStackHeightPx - with(density) { 10.dp.toPx() }
    } else {
        with(density) { 54.dp.toPx() }
    }

    Box(
        modifier = modifier.wrapContentSize(unbounded = true, align = Alignment.TopStart)
    ) {
        androidx.compose.foundation.layout.Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .wrapContentSize(unbounded = true, align = Alignment.TopCenter)
                .offset { IntOffset(clampedCardXPx.roundToInt(), targetYPx.roundToInt()) }
                .requiredWidth(cardWidthDp)
        ) {
            // 1. Clean 16:9 Thumbnail Image Card (Zero overlaid badges per YouTube standard)
            Box(
                modifier = Modifier
                    .requiredSize(width = cardWidthDp, height = cardHeightDp)
                    .shadow(elevation = 12.dp, shape = RoundedCornerShape(8.dp), spotColor = Color.Black.copy(alpha = 0.85f))
                    .background(Color(0xFF14161C), RoundedCornerShape(8.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
                    .clip(RoundedCornerShape(8.dp))
            ) {
                val bmp = currentBitmap
                if (bmp != null && !bmp.isRecycled) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    // Frosted placeholder gradient with play glyph
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF242834), Color(0xFF14161E))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(28.dp)) {
                            val playPath = Path().apply {
                                moveTo(size.width * 0.28f, size.height * 0.20f)
                                lineTo(size.width * 0.82f, size.height * 0.50f)
                                lineTo(size.width * 0.28f, size.height * 0.80f)
                                close()
                            }
                            drawPath(playPath, color = Color.White.copy(alpha = 0.35f))
                        }
                    }
                }
            }

            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(6.dp))

            // 2. Timestamp: "01:05 / 05:32" (Exact scrubbed position / total duration)
            val timeText = "${formatClockShort(targetMs)} / ${formatClockShort(durationMs)}"
            BasicText(
                text = timeText,
                style = TextStyle(
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    shadow = Shadow(color = Color.Black.copy(alpha = 0.90f), blurRadius = 4f)
                )
            )

            // 3. Chapter Title (clean secondary text beneath timestamp)
            if (hasChapter) {
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(2.dp))
                BasicText(
                    text = matchingChapter!!.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        shadow = Shadow(color = Color.Black.copy(alpha = 0.90f), blurRadius = 4f)
                    )
                )
            }
        }
    }
}
