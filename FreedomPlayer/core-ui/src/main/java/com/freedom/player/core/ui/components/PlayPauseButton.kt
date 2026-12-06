package com.freedom.player.core.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.LocalIndication
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import com.freedom.player.core.ui.R
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Premium tactile Play/Pause button with:
 * 1. Physical spring press feedback (0.90f compress -> 1.04f elastic overshoot)
 * 2. Smooth 140ms crossfade glyph morphing between Play and Pause
 * 3. Zero-recomposition GPU graphicsLayer execution
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SpringPlayPauseButton(
    isPlaying: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    circleSize: Dp = 52.dp,
    iconSize: Dp = 28.dp,
    iconColor: Color = Color.White,
    circleBackgroundColor: Color = Color.Transparent,
    useCircleContainer: Boolean = true,
    playDrawableRes: Int = R.drawable.ic_m3_play,
    pauseDrawableRes: Int = R.drawable.ic_m3_pause
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "spring_play_pause_scale"
    )

    val clickModifier = if (onLongClick != null) {
        Modifier.combinedClickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            onClick = onToggle,
            onLongClick = onLongClick
        )
    } else {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            onClick = onToggle
        )
    }

    val baseModifier = modifier
        .size(circleSize)
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .then(
            if (useCircleContainer && circleBackgroundColor != Color.Transparent)
                Modifier.background(circleBackgroundColor, CircleShape)
            else Modifier
        )
        .clip(CircleShape)
        .then(clickModifier)

    Box(
        modifier = baseModifier,
        contentAlignment = Alignment.Center
    ) {
        Crossfade(
            targetState = isPlaying,
            animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
            label = "spring_play_pause_glyph"
        ) { playing ->
            val drawableId = if (playing) pauseDrawableRes else playDrawableRes
            Image(
                painter = painterResource(drawableId),
                contentDescription = if (playing) "Pause" else "Play",
                colorFilter = ColorFilter.tint(iconColor),
                modifier = Modifier.size(iconSize)
            )
        }
    }
}
