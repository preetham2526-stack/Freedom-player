package com.freedom.player.core.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.settings.AppIconManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun StartupSplashScreen(
    appIconId: String,
    onAnimationFinished: () -> Unit
) {
    val colors = LocalFreedomColors.current
    val iconInfo = remember(appIconId) {
        AppIconManager.getIconById(appIconId)
    }

    val scale = remember { Animatable(0.75f) }
    val backdropAlpha = remember { Animatable(1f) }
    val contentAlpha = remember { Animatable(0f) }
    val glowPulse = remember { Animatable(0.3f) }

    LaunchedEffect(Unit) {
        launch {
            contentAlpha.animateTo(1f, tween(durationMillis = 180, easing = FastOutSlowInEasing))
        }
        launch {
            scale.animateTo(1f, tween(durationMillis = 260, easing = FastOutSlowInEasing))
        }
        launch {
            glowPulse.animateTo(
                targetValue = 0.85f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 400, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                )
            )
        }
        delay(260)
        launch {
            contentAlpha.animateTo(0f, tween(durationMillis = 160, easing = FastOutSlowInEasing))
        }
        backdropAlpha.animateTo(0f, tween(durationMillis = 160, easing = FastOutSlowInEasing))
        onAnimationFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = backdropAlpha.value }
            .background(Color(0xFF0D1117))
            .clickable { onAnimationFinished() },
        contentAlignment = Alignment.Center
    ) {
        // Subtle ambient radial glow behind logo
        Box(
            modifier = Modifier
                .size(160.dp)
                .scale(scale.value * 1.15f)
                .graphicsLayer { alpha = contentAlpha.value }
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            colors.accent.copy(alpha = glowPulse.value * 0.45f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer { alpha = contentAlpha.value }
        ) {
            // Branded Icon Tile
            Box(
                modifier = Modifier
                    .scale(scale.value)
                    .size(88.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(colors.surfaceContainer)
                    .border(1.5.dp, colors.accent.copy(alpha = 0.45f), RoundedCornerShape(22.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = iconInfo.previewResId),
                    contentDescription = "FreedomPlayer Logo",
                    modifier = Modifier.size(68.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // App Title
            BasicText(
                text = "FreedomPlayer",
                style = TextStyle(
                    color = colors.text,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Subtitle
            BasicText(
                text = "Pure Zero-Bloat Playback",
                style = TextStyle(
                    color = colors.textSecondary.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.4.sp
                )
            )
        }
    }
}
