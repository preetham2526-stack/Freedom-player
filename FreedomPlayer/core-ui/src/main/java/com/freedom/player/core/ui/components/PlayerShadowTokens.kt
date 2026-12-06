package com.freedom.player.core.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Universal YouTube-style lighting and shadow tokens for video overlays.
 *
 * Simulates natural ambient lighting from above:
 * 1. TextShadow: Micro downward grounding cast (0px X, 2px Y) with soft 3.5px Gaussian blur.
 *    Invisible against dark video, but creates crisp micro-contrast boundaries on pure white scenes.
 * 2. Silhouette Shadow: For bare frameless icons (when Pill is toggled OFF), casts a 1.2dp downward
 *    black silhouette underlay to prevent white glyphs from disappearing into high-key backgrounds.
 */
object PlayerShadowTokens {
    val TextShadow: Shadow = Shadow(
        color = Color.Black.copy(alpha = 0.75f),
        offset = Offset(x = 0f, y = 2f),
        blurRadius = 3.5f
    )

    val IconShadowOffset: Dp = 1.2.dp
    val IconShadowAlpha: Float = 0.70f

    /**
     * Helper to resolve TextShadow based on the layout's active Atmosphere config.
     */
    fun resolveTextShadow(enabled: Boolean = true): Shadow? {
        return if (enabled) TextShadow else null
    }
}

/**
 * CompositionLocal providing current text shadow state throughout player overlays.
 */
val LocalPlayerTextShadow = staticCompositionLocalOf<Shadow?> { null }

/**
 * CompositionLocal providing current icon silhouette shadow state throughout player overlays.
 */
val LocalPlayerIconShadow = staticCompositionLocalOf<Boolean> { true }

/**
 * Approach A: Dual-Layer Silhouette Icon Primitive.
 *
 * When shadowEnabled is true (e.g. bare floating icon without pill container):
 * Renders an exact silhouette underlay in 70% black shifted 1.2dp directly downward,
 * followed by the primary crisp foreground icon on top.
 *
 * GPU-accelerated, zero bitmap allocations, 100% compatible across all Android versions.
 */
@Composable
fun FloatingSilhouetteIcon(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    shadowEnabled: Boolean = true,
    shadowOffset: Dp = PlayerShadowTokens.IconShadowOffset,
    shadowAlpha: Float = PlayerShadowTokens.IconShadowAlpha
) {
    if (!shadowEnabled) {
        Image(
            painter = painter,
            contentDescription = contentDescription,
            colorFilter = ColorFilter.tint(tint),
            modifier = modifier
        )
    } else {
        Box(contentAlignment = Alignment.Center) {
            // Layer 1: Grounding Silhouette Underlay (directly downward)
            Image(
                painter = painter,
                contentDescription = null,
                colorFilter = ColorFilter.tint(Color.Black.copy(alpha = shadowAlpha)),
                modifier = modifier.offset(x = 0.dp, y = shadowOffset)
            )
            // Layer 2: Foreground Crisp Glyph
            Image(
                painter = painter,
                contentDescription = contentDescription,
                colorFilter = ColorFilter.tint(tint),
                modifier = modifier
            )
        }
    }
}
