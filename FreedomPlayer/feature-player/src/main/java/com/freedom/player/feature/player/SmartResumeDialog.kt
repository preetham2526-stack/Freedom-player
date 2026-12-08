package com.freedom.player.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.data.WatchState
import com.freedom.player.core.ui.LocalFreedomColors

/**
 * Resume playback dialog — shown before playing a previously-watched video.
 *
 * Design matches user screenshot:
 *   - Dynamic video title (never hardcoded)
 *   - "Do you wish to resume from where you stopped?"
 *   - Square checkbox "Use by default"
 *   - Flat text buttons: START OVER | RESUME (in accent colour)
 *   - Portrait-only (orientation locked by caller, no internal rotation handling)
 */
@Composable
fun SmartResumeDialog(
    title: String,
    @Suppress("UNUSED_PARAMETER") watchState: WatchState,
    onCancel: () -> Unit = {},
    onStartOver: (useByDefault: Boolean) -> Unit,
    onResume: (useByDefault: Boolean) -> Unit
) {
    // Full-screen black backdrop — tapping outside dismisses (same as pressing Back)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(onClick = onCancel),
        contentAlignment = Alignment.Center
    ) {
        SmartResumeCard(
            title = title,
            onStartOver = onStartOver,
            onResume = onResume,
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth(0.90f)
        )
    }
}

/**
 * Reusable M3 resume prompt card shared across folder-open [SmartResumeDialog],
 * in-player landscape/portrait prompts, sidepanel/State-2 overlays, and miniplayer.
 */
@Composable
fun SmartResumeCard(
    title: String,
    onStartOver: (useByDefault: Boolean) -> Unit,
    onResume: (useByDefault: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val colors = LocalFreedomColors.current
    var useByDefault by remember(title) { mutableStateOf(false) }
    val cardShape = RoundedCornerShape(28.dp)

    // Dialog card — consumes clicks so backdrop dismiss doesn't fire through it
    Box(
        modifier = modifier
            .clip(cardShape)
            .background(colors.surfaceContainerHigh)
            .border(1.dp, colors.outlineVariant, cardShape)
            .clickable(enabled = false) {}
            .padding(if (compact) 18.dp else 24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            // Video title — dynamic, never hardcoded
            BasicText(
                text = title,
                maxLines = if (compact) 1 else 2,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    color = colors.text,
                    fontSize = if (compact) 15.sp else 17.sp,
                    fontWeight = FontWeight.Bold
                )
            )

            Spacer(modifier = Modifier.height(if (compact) 6.dp else 10.dp))

            // Question
            BasicText(
                text = "Do you wish to resume from where you stopped?",
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    color = colors.onSurfaceVariant,
                    fontSize = if (compact) 13.sp else 14.sp,
                    lineHeight = if (compact) 18.sp else 20.sp
                )
            )

            Spacer(modifier = Modifier.height(if (compact) 10.dp else 16.dp))

            // Checkbox row — "Use by default"
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { useByDefault = !useByDefault }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .border(
                            width = 1.5.dp,
                            color = if (useByDefault) colors.playerAccent
                                    else colors.onSurfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(4.dp)
                        )
                        .background(
                            if (useByDefault) colors.playerAccent else Color.Transparent,
                            RoundedCornerShape(4.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (useByDefault) {
                        BasicText(
                            text = "✓",
                            style = TextStyle(
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                BasicText(
                    text = "Use by default",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        color = colors.text.copy(alpha = 0.85f),
                        fontSize = if (compact) 13.sp else 14.sp
                    )
                )
            }

            Spacer(modifier = Modifier.height(if (compact) 14.dp else 24.dp))

            // Action buttons — M3 buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onStartOver(useByDefault) }
                        .padding(horizontal = if (compact) 12.dp else 16.dp, vertical = 10.dp)
                ) {
                    BasicText(
                        text = "START OVER",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            color = colors.onSurfaceVariant,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.playerAccent)
                        .clickable { onResume(useByDefault) }
                        .padding(horizontal = if (compact) 14.dp else 18.dp, vertical = 10.dp)
                ) {
                    BasicText(
                        text = "RESUME",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

