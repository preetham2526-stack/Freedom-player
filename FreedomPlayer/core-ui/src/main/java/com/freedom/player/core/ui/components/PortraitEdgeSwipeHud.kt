package com.freedom.player.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.ui.LocalFreedomColors

/**
 * Slim Cinema Glass Edge Capsule HUD dedicated exclusively to Portrait State 1.
 * Completely decoupled from Landscape [SwipeGestureHud] styles so Brightness and
 * Volume indicators stay hugged to the opposite screen edges without blocking the center video.
 */
@Composable
fun PortraitEdgeSwipeHud(
    isVisible: Boolean,
    type: SwipeHudType,
    fraction: Float,
    displayValue: String,
    modifier: Modifier = Modifier
) {
    val animatedFraction by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "portrait_edge_hud_fraction"
    )
    val colors = LocalFreedomColors.current
    val fillColor = when (type) {
        SwipeHudType.VOLUME -> colors.volumeColor
        SwipeHudType.BRIGHTNESS -> colors.brightnessColor
        SwipeHudType.SPEED -> Color(0xFF10B981)
    }

    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn(tween(140)) + scaleIn(tween(140), initialScale = 0.92f),
        exit = fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.94f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .width(34.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xD8141418))
                .border(0.75.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
                .padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            BasicText(
                text = displayValue,
                maxLines = 1,
                overflow = TextOverflow.Clip,
                style = TextStyle(
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                )
            )
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(104.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f)),
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(animatedFraction)
                        .clip(CircleShape)
                        .background(fillColor)
                )
            }
            MorpheTieredIcon(
                type = type,
                fraction = animatedFraction,
                color = Color.White,
                size = 15.dp
            )
        }
    }
}

/**
 * Sleek horizontal Cinema Glass speed pill pinned in the upper dark letterbox area
 * during portrait speed-swipe gestures so the center video stays unobstructed.
 */
@Composable
fun PortraitEdgeSpeedHud(
    isVisible: Boolean,
    fraction: Float,
    displayValue: String,
    modifier: Modifier = Modifier
) {
    val animatedFraction by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "portrait_edge_speed_fraction"
    )

    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn(tween(140)) + scaleIn(tween(140), initialScale = 0.92f),
        exit = fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.94f),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(Color(0xD8141418))
                .border(0.75.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MorpheTieredIcon(
                type = SwipeHudType.SPEED,
                fraction = animatedFraction,
                color = Color(0xFF10B981),
                size = 15.dp
            )
            Box(
                modifier = Modifier
                    .width(72.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f)),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animatedFraction)
                        .clip(CircleShape)
                        .background(Color(0xFF10B981))
                )
            }
            BasicText(
                text = displayValue,
                maxLines = 1,
                style = TextStyle(
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                )
            )
        }
    }
}
