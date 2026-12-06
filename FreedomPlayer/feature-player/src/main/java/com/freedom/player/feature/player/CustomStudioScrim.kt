package com.freedom.player.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.freedom.player.core.data.*
import com.freedom.player.core.ui.components.*


/**
 * Parametric shadow paper (scrim) providing contrast behind controls.
 * Top/bottom and custom scrims are user-tunable, while navigation edge scrim remains permanent.
 */
@Composable
internal fun RenderStudioScrim(scrim: StudioScrim, latchedBars: PaddingValues = PaddingValues()) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val canvasHeight = maxHeight.value.coerceAtLeast(240f)
        val resolvedHeightDp = scrim.resolveHeightDp(canvasHeight)

        val baseColor = runCatching { Color(android.graphics.Color.parseColor(scrim.colorHex)) }.getOrDefault(Color.Black)
        val scrimColor = baseColor.copy(alpha = scrim.opacity.coerceIn(0f, 1f))

        if (scrim.id == "scrim_youtube") {
            val master = scrim.opacity.coerceIn(0f, 1f)
            // Exact YouTube Ground Truth (res/layout/zmf.xml + res/drawable/p51.xml)
            // Layer 1: Full-screen uniform base dim (ytOverlayBackgroundMedium = ~35% black)
            val baseDimAlpha = 0.35f * master
            // Layer 2 & 3: 180dp gradients (startColor #A0000000 = 62.7% black, 80% centerColor #10000000 = 6.27% black, end transparent)
            val startAlpha = 0.627f * master
            val centerAlpha = 0.063f * master
            val scrimHeight = resolvedHeightDp.dp

            // LAYER 1: Full-Screen Uniform Base Scrim
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(baseColor.copy(alpha = baseDimAlpha))
            )

            // LAYER 2: Top Gradient Scrim (180dp)
            val topBrush = Brush.verticalGradient(
                0.00f to baseColor.copy(alpha = startAlpha),
                0.80f to baseColor.copy(alpha = centerAlpha),
                1.00f to Color.Transparent
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(scrimHeight)
                    .background(topBrush)
            )

            // LAYER 3: Bottom Gradient Scrim (180dp, rotated 180 deg)
            val bottomBrush = Brush.verticalGradient(
                0.00f to Color.Transparent,
                0.20f to baseColor.copy(alpha = centerAlpha),
                1.00f to baseColor.copy(alpha = startAlpha)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(scrimHeight)
                    .background(bottomBrush)
            )
            return@BoxWithConstraints
        }

        val brush = when {
            scrim.yPercent <= 0.25f -> {
                when (scrim.diffusion) {
                    "uniform" -> Brush.verticalGradient(listOf(scrimColor, scrimColor))
                    "linear" -> Brush.verticalGradient(listOf(scrimColor, Color.Transparent))
                    else -> { // "feathered" (MPV cubic curve)
                        Brush.verticalGradient(
                            0.0f to scrimColor,
                            0.25f to scrimColor.copy(alpha = scrim.opacity * 0.90f),
                            0.55f to scrimColor.copy(alpha = scrim.opacity * 0.55f),
                            0.80f to scrimColor.copy(alpha = scrim.opacity * 0.20f),
                            1.0f to Color.Transparent
                        )
                    }
                }
            }
            scrim.yPercent >= 0.75f -> {
                when (scrim.diffusion) {
                    "uniform" -> Brush.verticalGradient(listOf(scrimColor, scrimColor))
                    "linear" -> Brush.verticalGradient(listOf(Color.Transparent, scrimColor))
                    else -> { // "feathered" (MPV cubic curve)
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.20f to scrimColor.copy(alpha = scrim.opacity * 0.20f),
                            0.45f to scrimColor.copy(alpha = scrim.opacity * 0.55f),
                            0.75f to scrimColor.copy(alpha = scrim.opacity * 0.90f),
                            1.0f to scrimColor
                        )
                    }
                }
            }
            else -> {
                when (scrim.diffusion) {
                    "uniform" -> Brush.verticalGradient(listOf(scrimColor, scrimColor))
                    "linear" -> Brush.verticalGradient(listOf(Color.Transparent, scrimColor, Color.Transparent))
                    else -> Brush.verticalGradient(listOf(Color.Transparent, scrimColor, Color.Transparent))
                }
            }
        }

        val shape = if (scrim.cornerRadiusDp > 0f) RoundedCornerShape(scrim.cornerRadiusDp.dp) else RectangleShape
        val isFullWidth = scrim.widthPercent >= 99.5f
        val align = if (isFullWidth) {
            if (scrim.yPercent <= 0.25f) Alignment.TopCenter else Alignment.BottomCenter
        } else {
            BiasAlignment(
                horizontalBias = (scrim.xPercent * 2f - 1f).coerceIn(-1f, 1f),
                verticalBias = if (scrim.yPercent <= 0.25f) -1f else 1f
            )
        }
        Box(
            modifier = Modifier
                .align(align)
                .fillMaxWidth(fraction = (scrim.widthPercent / 100f).coerceIn(0.05f, 1.0f))
                .height(resolvedHeightDp.dp)
                .clip(shape)
                .background(brush)
        )
    }
}

