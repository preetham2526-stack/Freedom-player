package com.freedom.player.feature.browser

import android.graphics.Bitmap
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.playback.FreedomVideoSurface
import com.freedom.player.core.playback.NativeThumbnailer
import com.freedom.player.core.ui.R
import com.freedom.player.core.ui.components.PauseIcon
import com.freedom.player.core.ui.components.PlayIcon
import com.freedom.player.core.ui.components.cleanDisplayTitle
import `is`.xyz.mpv.MPVLib
import kotlinx.coroutines.delay

/**
 * Authentic YouTube Tablet-style Floating Mini-Player.
 * Conforms to extracted YouTube APK tokens:
 * - 16:9 Live hardware video playback surface on top
 * - 44dp bottom chin with video title and action buttons:
 *   [ ↺ 10s ] Rewind 10s, [ ▶ / ⏸ ] Play/Pause, [ 10s ↻ ] Forward 10s, [ ✕ ] Close
 * - Hairline red time progress bar at the very bottom edge
 * - Swiping UP or tapping expands smoothly back into Portrait Mode (State 2)
 * - Swiping RIGHT dismisses and stops playback
 */
@Composable
fun BrowserYouTubeMiniPlayer(
    title: String,
    path: String,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    onExpand: () -> Unit,
    onDismiss: () -> Unit,
    onTogglePlay: () -> Unit,
    modifier: Modifier = Modifier,
    animationScale: Float = 1.0f,
    isBottomNavVisible: Boolean = true
) {
    var dragAccumY by remember { mutableStateOf(0f) }
    var dragAccumX by remember { mutableStateOf(0f) }
    var livePosMs by remember { mutableStateOf(positionMs) }
    var liveDurMs by remember { mutableStateOf(durationMs) }
    var isLivePlaying by remember { mutableStateOf(isPlaying) }

    // Live polling for MPV playback status & progress while miniplayer is visible
    LaunchedEffect(path) {
        while (true) {
            val paused = runCatching { MPVLib.getPropertyBoolean("pause") }.getOrNull()
            if (paused != null) {
                isLivePlaying = !paused
            }
            val pos = runCatching { MPVLib.getPropertyDouble("time-pos") }.getOrNull()
            if (pos != null && pos >= 0) {
                livePosMs = (pos * 1000.0).toLong()
            }
            val dur = runCatching { MPVLib.getPropertyDouble("duration") }.getOrNull()
            if (dur != null && dur > 0) {
                liveDurMs = (dur * 1000.0).toLong()
            }
            delay(250)
        }
    }

    // High-fidelity thumbnail placeholder while surface initializes
    val context = androidx.compose.ui.platform.LocalContext.current
    val thumbBitmap by produceState<Bitmap?>(initialValue = null, key1 = path) {
        value = null // Instantly clear previous video thumbnail on track switch
        val cached = ThumbnailEngine.getCachedOrDisk(context, 0, 0, filePath = path)
        if (cached != null) {
            value = cached
            return@produceState
        }
        val extracted = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            if (NativeThumbnailer.isAvailable()) {
                NativeThumbnailer.extractFrame(
                    filePath = path,
                    timeUs = 0L,
                    width = 512,
                    height = 288
                )
            } else null
        }
        if (extracted != null && !ThumbnailEngine.isBlackFrame(extracted)) {
            value = extracted
        }
    }

    val enterExitDuration = (260 * animationScale).toInt().coerceAtLeast(0)

    val bottomMargin by animateDpAsState(
        targetValue = if (isBottomNavVisible) 56.dp else 0.dp,
        animationSpec = tween((250 * animationScale).toInt().coerceAtLeast(100), easing = FastOutSlowInEasing),
        label = "miniPlayerBottomMargin"
    )

    AnimatedVisibility(
        visible = true,
        enter = slideInVertically(
            initialOffsetY = { -it / 2 },
            animationSpec = tween(enterExitDuration, easing = FastOutSlowInEasing)
        ) + scaleIn(
            initialScale = 1.05f,
            animationSpec = tween(enterExitDuration, easing = FastOutSlowInEasing)
        ) + fadeIn(animationSpec = tween(enterExitDuration)),
        exit = slideOutVertically(
            targetOffsetY = { -it / 2 },
            animationSpec = tween(enterExitDuration, easing = FastOutSlowInEasing)
        ) + scaleOut(
            targetScale = 1.05f,
            animationSpec = tween(enterExitDuration, easing = FastOutSlowInEasing)
        ) + fadeOut(animationSpec = tween(enterExitDuration))
    ) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = bottomMargin)
                .height(56.dp)
                .background(Color(0xFF212121))
                .border(0.5.dp, Color.White.copy(alpha = 0.12f))
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = {
                            dragAccumY = 0f
                            dragAccumX = 0f
                        },
                        onDragEnd = {
                            if (dragAccumY < -50f) {
                                // Swipe UP: Expand smoothly into Portrait Mode
                                onExpand()
                            } else if (dragAccumY > 50f || dragAccumX > 80f) {
                                // Swipe DOWN or RIGHT: Dismiss mini-player
                                onDismiss()
                            }
                            dragAccumY = 0f
                            dragAccumX = 0f
                        },
                        onDragCancel = {
                            dragAccumY = 0f
                            dragAccumX = 0f
                        }
                    ) { change, dragAmount ->
                        change.consume()
                        dragAccumY += dragAmount.y
                        dragAccumX += dragAmount.x
                    }
                }
                .clickable { onExpand() }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. Left Section: Live Video Surface preview
                Box(
                    modifier = Modifier
                        .padding(start = 4.dp, top = 4.dp, bottom = 4.dp)
                        .width(76.dp)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black)
                ) {
                    if (thumbBitmap != null) {
                        Image(
                            bitmap = thumbBitmap!!.asImageBitmap(),
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    FreedomVideoSurface(
                        modifier = Modifier.fillMaxSize(),
                        videoPath = path,
                        getResumePositionMs = { livePosMs }
                    )

                    if (!isLivePlaying) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.25f))
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                // 2. Middle Section: Video Title
                BasicText(
                    text = cleanDisplayTitle(title),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 6.dp)
                )

                // 3. Right Section: Play/Pause button + Close button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Play / Pause Toggle
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable { onTogglePlay() },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isLivePlaying) {
                            PauseIcon(color = Color.White, size = 18.dp)
                        } else {
                            PlayIcon(color = Color.White, size = 18.dp)
                        }
                    }

                    // Close [ ✕ ]
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_m3_close),
                            contentDescription = "Close",
                            colorFilter = ColorFilter.tint(Color.White.copy(alpha = 0.85f)),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            // Hairline Red Time Scrubber Bar at the very bottom edge of ribbon
            val progressFraction = if (liveDurMs > 0) {
                (livePosMs.toFloat() / liveDurMs.toFloat()).coerceIn(0f, 1f)
            } else 0f

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .align(Alignment.BottomCenter)
                    .background(Color.White.copy(alpha = 0.15f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(fraction = progressFraction)
                        .background(Color(0xFFFF0000))
                )
            }
        }
    }
}
