@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class
)

package com.freedom.player.feature.browser

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.contrastTextOn
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.components.StarIcon

/**
 * Clean Video Card with 16:9 thumbnail, red "NEW" badge, and duration.
 * Uses .aspectRatio(16f/9f) so 1, 2, 3, or 4 columns are never squashed.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun VideoCardV2(
    video: MediaFile,
    thumbEngine: ThumbnailEngine,
    isUnwatched: Boolean,
    isAlreadyPlayed: Boolean = false,
    isLastPlayed: Boolean = false,
    isHighlighted: Boolean = false,
    isFavorite: Boolean = false,
    isSelected: Boolean,
    selectionMode: Boolean,
    framePositionPercent: Float = thumbEngine.framePositionPercent,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = LocalFreedomColors.current
    var thumbnailBitmap by remember(video.id, video.dateModifiedMs, framePositionPercent) {
        mutableStateOf(thumbEngine.getCached(video.id, video.dateModifiedMs, framePositionPercent))
    }

    val highlightAlpha = remember { Animatable(0f) }
    LaunchedEffect(isHighlighted) {
        if (isHighlighted) {
            highlightAlpha.snapTo(0f)
            // Blink twice: 0 -> 1 -> 0 -> 1 -> 0
            highlightAlpha.animateTo(1f, tween(durationMillis = 220, easing = FastOutSlowInEasing))
            highlightAlpha.animateTo(0f, tween(durationMillis = 220, easing = FastOutSlowInEasing))
            highlightAlpha.animateTo(1f, tween(durationMillis = 220, easing = FastOutSlowInEasing))
            highlightAlpha.animateTo(0f, tween(durationMillis = 280, easing = FastOutSlowInEasing))
        } else {
            highlightAlpha.snapTo(0f)
        }
    }

    LaunchedEffect(video.id, video.dateModifiedMs, framePositionPercent) {
        if (thumbnailBitmap == null) {
            val bmp = thumbEngine.loadThumbnail(video.id, video.uri, video.dateModifiedMs, video.path, framePositionPercent)
            thumbnailBitmap = bmp
        }
    }

    val cardBg = when {
        isSelected -> colors.accent.copy(alpha = 0.16f)
        isLastPlayed -> colors.accent.copy(alpha = 0.08f)
        else -> colors.surface
    }
    val cardBorderModifier = when {
        isSelected -> Modifier
            .border(1.5.dp, colors.accent.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
        highlightAlpha.value > 0.01f -> Modifier
            .border(2.dp, colors.accent.copy(alpha = highlightAlpha.value * 0.95f), RoundedCornerShape(22.dp))
        else -> Modifier
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(cardBg)
            .then(cardBorderModifier)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(7.dp),
        horizontalAlignment = Alignment.Start
    ) {
        // 16:9 Thumbnail Container (scales cleanly for any column count)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.surfaceContainer),
            contentAlignment = Alignment.Center
        ) {
            thumbnailBitmap?.let { bmp ->
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    filterQuality = FilterQuality.Low,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // High-contrast badge "NEW" pill on top-left of thumbnail
            if (isUnwatched && !selectionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(colors.badgeColor)
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    BasicText(
                        text = "NEW",
                        style = TextStyle(
                            color = contrastTextOn(colors.badgeColor),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.4.sp
                        )
                    )
                }
            } else if (isAlreadyPlayed && !selectionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(5.dp)
                        .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    BasicText(
                        text = "WATCHED",
                        style = TextStyle(
                            color = colors.accent,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            // Selection Checkmark on top-right of thumbnail
            if (selectionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) colors.accent else Color.Black.copy(alpha = 0.5f))
                        .border(1.5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        val checkTint = contrastTextOn(colors.accent)
                        Canvas(modifier = Modifier.size(10.dp)) {
                            val w = size.width
                            val h = size.height
                            val stroke = 2f.dp.toPx()
                            drawLine(checkTint, Offset(w * 0.15f, h * 0.5f), Offset(w * 0.45f, h * 0.8f), strokeWidth = stroke, cap = StrokeCap.Round)
                            drawLine(checkTint, Offset(w * 0.45f, h * 0.8f), Offset(w * 0.85f, h * 0.2f), strokeWidth = stroke, cap = StrokeCap.Round)
                        }
                    }
                }
            } else if (isFavorite) {
                // Star symbol on translucent pill inside video thumb at top-right corner
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(5.dp))
                        .border(0.6.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(5.dp))
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    StarIcon(
                        color = FreedomPalette.StarGold,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }

            // Duration badge at bottom-right of thumbnail
            val durationStr = formatDuration(video.durationMillis)
            if (durationStr.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .background(Color.Black.copy(alpha = 0.68f), RoundedCornerShape(3.dp))
                        .padding(horizontal = 4.dp, vertical = 1.5.dp)
                ) {
                    BasicText(
                        text = durationStr,
                        style = TextStyle(
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.3.sp
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Video title (left-aligned, blue when last played, clean display name with 21sp breathing room)
        BasicText(
            text = cleanDisplayTitle(video.name),
            style = TextStyle(
                color = if (isSelected || isLastPlayed) colors.accent else colors.text,
                fontSize = 14.sp,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Default,
                fontWeight = FontWeight.Normal,
                textAlign = TextAlign.Start,
                lineHeight = 21.sp
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp)
        )
    }
}

/**
 * List view row for video files with 16:9 thumbnail on left and details on right.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun VideoListRowV2(
    video: MediaFile,
    thumbEngine: ThumbnailEngine,
    isUnwatched: Boolean,
    isAlreadyPlayed: Boolean = false,
    isLastPlayed: Boolean = false,
    isHighlighted: Boolean = false,
    isFavorite: Boolean = false,
    isSelected: Boolean,
    selectionMode: Boolean,
    framePositionPercent: Float = thumbEngine.framePositionPercent,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = LocalFreedomColors.current
    var thumbnailBitmap by remember(video.id, video.dateModifiedMs, framePositionPercent) {
        mutableStateOf(thumbEngine.getCached(video.id, video.dateModifiedMs, framePositionPercent))
    }

    val highlightAlpha = remember { Animatable(0f) }
    LaunchedEffect(isHighlighted) {
        if (isHighlighted) {
            highlightAlpha.snapTo(0f)
            // Blink twice: 0 -> 1 -> 0 -> 1 -> 0
            highlightAlpha.animateTo(1f, tween(durationMillis = 220, easing = FastOutSlowInEasing))
            highlightAlpha.animateTo(0f, tween(durationMillis = 220, easing = FastOutSlowInEasing))
            highlightAlpha.animateTo(1f, tween(durationMillis = 220, easing = FastOutSlowInEasing))
            highlightAlpha.animateTo(0f, tween(durationMillis = 280, easing = FastOutSlowInEasing))
        } else {
            highlightAlpha.snapTo(0f)
        }
    }

    LaunchedEffect(video.id, video.dateModifiedMs, framePositionPercent) {
        if (thumbnailBitmap == null) {
            val bmp = thumbEngine.loadThumbnail(video.id, video.uri, video.dateModifiedMs, video.path, framePositionPercent)
            thumbnailBitmap = bmp
        }
    }

    val rowBg = when {
        isSelected -> colors.accent.copy(alpha = 0.16f)
        isLastPlayed -> colors.accent.copy(alpha = 0.08f)
        else -> colors.surface
    }
    val rowBorderModifier = when {
        isSelected -> Modifier
            .border(1.5.dp, colors.accent.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
        highlightAlpha.value > 0.01f -> Modifier
            .border(2.dp, colors.accent.copy(alpha = highlightAlpha.value * 0.95f), RoundedCornerShape(20.dp))
        else -> Modifier
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(rowBg)
            .then(rowBorderModifier)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = 8.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 16:9 Thumbnail on left
        Box(
            modifier = Modifier
                .width(116.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.surfaceContainer),
            contentAlignment = Alignment.Center
        ) {
            thumbnailBitmap?.let { bmp ->
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    filterQuality = FilterQuality.Low,
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (isUnwatched && !selectionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .clip(CircleShape)
                        .background(colors.badgeColor)
                        .padding(horizontal = 6.dp, vertical = 1.5.dp)
                ) {
                    BasicText(
                        text = "NEW",
                        style = TextStyle(color = contrastTextOn(colors.badgeColor), fontSize = 8.sp, fontWeight = FontWeight.ExtraBold)
                    )
                }
            } else if (isAlreadyPlayed && !selectionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(3.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    BasicText(
                        text = "WATCHED",
                        style = TextStyle(color = colors.accent, fontSize = 7.5.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }

            if (video.durationMillis > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(3.dp)
                        .background(Color.Black.copy(alpha = 0.75f), RoundedCornerShape(3.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    BasicText(
                        text = formatDuration(video.durationMillis),
                        style = TextStyle(color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Medium)
                    )
                }
            }

            if (selectionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) colors.accent else Color.Black.copy(alpha = 0.5f))
                        .border(1.5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        val checkTint = contrastTextOn(colors.accent)
                        Canvas(modifier = Modifier.size(9.dp)) {
                            val w = size.width
                            val h = size.height
                            val stroke = 2f.dp.toPx()
                            drawLine(checkTint, Offset(w * 0.15f, h * 0.5f), Offset(w * 0.45f, h * 0.8f), strokeWidth = stroke, cap = StrokeCap.Round)
                            drawLine(checkTint, Offset(w * 0.45f, h * 0.8f), Offset(w * 0.85f, h * 0.2f), strokeWidth = stroke, cap = StrokeCap.Round)
                        }
                    }
                }
            } else if (isFavorite) {
                // Star symbol on translucent pill inside video thumb at top-right corner
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                        .border(0.6.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 3.5.dp, vertical = 1.5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    StarIcon(
                        color = FreedomPalette.StarGold,
                        modifier = Modifier.size(10.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Title and details on right (title blue when last played)
        Column(modifier = Modifier.weight(1f)) {
            BasicText(
                text = cleanDisplayTitle(video.name),
                style = TextStyle(
                    color = if (isSelected || isLastPlayed) colors.accent else colors.text,
                    fontSize = 13.5.sp,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Default,
                    fontWeight = if (isLastPlayed) FontWeight.SemiBold else FontWeight.Medium
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            val dateStr = if (video.dateModifiedMs > 0) SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(video.dateModifiedMs)) else ""
            val sub = listOf(formatSize(video.sizeBytes), dateStr).filter { it.isNotBlank() }.joinToString(" • ")
            BasicText(
                text = sub,
                style = TextStyle(color = colors.textSecondary, fontSize = 11.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
