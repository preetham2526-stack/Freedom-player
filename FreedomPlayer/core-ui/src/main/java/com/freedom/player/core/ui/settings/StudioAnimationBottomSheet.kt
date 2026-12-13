package com.freedom.player.core.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * Dedicated Atmosphere selector for Controls Animation transition physics.
 */
@Composable
fun StudioAnimationBottomSheet(
    currentAnimation: String,
    onSelectAnimation: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current

    val options = listOf(
        AnimationOption(
            id = "fade",
            title = "Fade (MX Player Pro)",
            badge = "RECOMMENDED",
            description = "Pure simultaneous 260ms alpha crossfade. Smooth, zero displacement."
        ),
        AnimationOption(
            id = "youtube_fade",
            title = "YouTube Asymmetric Fade",
            badge = "SNAPPY",
            description = "Instant 140ms ease-out appear on tap with a gentle 300ms lingering fade-out."
        ),
        AnimationOption(
            id = "staggered",
            title = "Layered Stagger (Media3 / MX)",
            badge = "LAYERED",
            description = "Top bar glides down, bottom seekbar glides up with 35ms stagger, center crossfades."
        ),
        AnimationOption(
            id = "dissolve",
            title = "Cinema Dissolve (OLED)",
            badge = "THEATER",
            description = "Unhurried 400ms theatrical cubic dissolve for calm dark-room viewing."
        ),
        AnimationOption(
            id = "instant",
            title = "Instant (Performance)",
            badge = "0ms FAST",
            description = "Immediate 0ms snap with zero animation delay (mpv style)."
        )
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(StudioDesignTokens.ScrimModalDim)
                .clickable { onDismiss() },
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.90f)
                    .clip(RoundedCornerShape(28.dp))
                    .background(StudioDesignTokens.Surface1)
                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(28.dp))
                    .clickable(enabled = false) {}
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        BasicText(
                            text = "Controls Animation",
                            style = TextStyle(
                                color = StudioDesignTokens.InkPrimary,
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        BasicText(
                            text = "Atmosphere OSD entry & exit transition physics.",
                            style = TextStyle(
                                color = StudioDesignTokens.InkMuted,
                                fontSize = 11.5.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.Hairline, CircleShape)
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            text = "✕",
                            style = TextStyle(
                                color = StudioDesignTokens.InkSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }

                // Options list
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    options.forEach { opt ->
                        val isSelected = currentAnimation.equals(opt.id, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.12f) else StudioDesignTokens.Surface2)
                                .border(
                                    1.dp,
                                    if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    onSelectAnimation(opt.id)
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        BasicText(
                                            text = opt.title,
                                            style = TextStyle(
                                                color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkPrimary,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            BasicText(
                                                text = opt.badge,
                                                style = TextStyle(
                                                    color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkMuted,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    BasicText(
                                        text = opt.description,
                                        style = TextStyle(
                                            color = StudioDesignTokens.InkMuted,
                                            fontSize = 11.sp
                                        ),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                // Selection Indicator
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) StudioDesignTokens.AccentPrimary else Color.Transparent)
                                        .border(
                                            1.5.dp,
                                            if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.HairlineStrong,
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(StudioDesignTokens.OnAccentPrimary)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Done Button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(CircleShape)
                        .background(StudioDesignTokens.AccentPrimary)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "Done",
                        style = TextStyle(
                            color = StudioDesignTokens.OnAccentPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

private data class AnimationOption(
    val id: String,
    val title: String,
    val badge: String,
    val description: String
)

