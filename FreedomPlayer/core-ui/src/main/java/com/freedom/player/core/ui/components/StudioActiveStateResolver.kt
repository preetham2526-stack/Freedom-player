package com.freedom.player.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.freedom.player.core.data.StudioActiveColorMode
import com.freedom.player.core.data.StudioActiveIndicator
import com.freedom.player.core.data.StudioPillGlowOverride
import com.freedom.player.core.data.StudioToken

/**
 * Resolved visual state for a Studio action button (both Pill-ON and Frameless).
 * Single source of truth shared across runtime rendering, Studio Live Preview,
 * and Pill/Token configuration sheets.
 */
data class StudioActiveVisuals(
    val isEffectiveActive: Boolean,
    val hasPill: Boolean,
    val pillGlowEnabled: Boolean,
    val pillActiveColor: Color,
    val indicatorStyle: String,
    val indicatorColor: Color,
    val isInvertActive: Boolean,
    val isHaloRingActive: Boolean,
    val isAccentTintActive: Boolean,
    val isCornerDotActive: Boolean,
    val isBaseDashActive: Boolean,
    val isMorphFillActive: Boolean,
    val baseContentColor: Color = Color.White
) {
    fun resolveContentTint(contentAlpha: Float = 1.0f): Color {
        return when {
            isInvertActive -> Color.Black.copy(alpha = contentAlpha)
            isAccentTintActive -> indicatorColor.copy(alpha = contentAlpha)
            else -> baseContentColor.copy(alpha = contentAlpha)
        }
    }
}

object StudioActiveStateResolver {
    val ICE_BLUE = Color(0xFF90CAF9)
    val AMBER = Color(0xFFF59E0B)
    val SIGNAL_RED = Color(0xFFFF3B30)

    fun parseHexColor(hex: String?, fallback: Color): Color {
        if (hex.isNullOrBlank()) return fallback
        return runCatching {
            val normalized = if (hex.startsWith("#")) hex else "#$hex"
            Color(android.graphics.Color.parseColor(normalized))
        }.getOrDefault(fallback)
    }

    fun resolveColor(
        mode: String?,
        customHex: String?,
        themeAccent: Color,
        pillColor: Color? = null
    ): Color {
        return when (mode) {
            StudioActiveColorMode.FOLLOW_PILL -> pillColor ?: themeAccent
            StudioActiveColorMode.THEME_ACCENT, "accent" -> themeAccent
            StudioActiveColorMode.ICE_BLUE -> ICE_BLUE
            StudioActiveColorMode.WHITE -> Color.White
            StudioActiveColorMode.AMBER -> AMBER
            StudioActiveColorMode.RED -> SIGNAL_RED
            StudioActiveColorMode.CUSTOM -> parseHexColor(customHex, themeAccent)
            else -> themeAccent
        }
    }

    fun resolvePillActiveColor(
        spec: PillSpec,
        token: StudioToken? = null,
        themeAccent: Color
    ): Color {
        val mode = token?.pillActiveColorMode?.takeIf { it.isNotBlank() } ?: spec.activeColorMode
        val customHex = if (token?.pillActiveColorMode != null) {
            token.pillActiveColorHex
        } else {
            spec.activeColorHex
        }
        return resolveColor(mode = mode, customHex = customHex, themeAccent = themeAccent)
    }

    fun resolvePillGlowEnabled(
        spec: PillSpec,
        token: StudioToken? = null
    ): Boolean {
        return when (token?.pillGlowOverride) {
            StudioPillGlowOverride.ON -> true
            StudioPillGlowOverride.OFF -> false
            else -> spec.activeGlowEnabled
        }
    }

    fun resolveActiveVisuals(
        token: StudioToken,
        spec: PillSpec,
        hasPill: Boolean,
        isActive: Boolean,
        isToggleable: Boolean,
        isAvailable: Boolean = true,
        themeAccent: Color,
        solidActive: Boolean = false
    ): StudioActiveVisuals {
        val isEffectiveActive = (isActive || token.isSimulatingActive) && isToggleable && isAvailable
        val pillGlowEnabled = hasPill && resolvePillGlowEnabled(spec, token)
        val pillActiveColor = resolvePillActiveColor(spec, token, themeAccent)
        val indicatorStyle = token.activeIndicatorStyle.ifBlank { StudioActiveIndicator.MORPH_FILL }
        val indicatorColor = resolveColor(
            mode = token.activeIndicatorColor,
            customHex = token.activeIndicatorColorHex,
            themeAccent = themeAccent,
            pillColor = pillActiveColor
        )

        val isInvertActive = (isEffectiveActive && indicatorStyle == StudioActiveIndicator.INVERT) || (!hasPill && solidActive)
        val isHaloRingActive = isEffectiveActive && indicatorStyle == StudioActiveIndicator.HALO_RING
        val isAccentTintActive = isEffectiveActive && indicatorStyle == StudioActiveIndicator.ACCENT_TINT
        val isCornerDotActive = isEffectiveActive && indicatorStyle == StudioActiveIndicator.CORNER_DOT
        val isBaseDashActive = isEffectiveActive && indicatorStyle == StudioActiveIndicator.BASE_DASH
        val isMorphFillActive = isEffectiveActive && indicatorStyle == StudioActiveIndicator.MORPH_FILL
        val baseContentColor = spec.resolveContentColor(
            hasPill = hasPill,
            isActive = isEffectiveActive,
            isInvertActive = isInvertActive,
            indicatorColor = indicatorColor
        )

        return StudioActiveVisuals(
            isEffectiveActive = isEffectiveActive,
            hasPill = hasPill,
            pillGlowEnabled = pillGlowEnabled,
            pillActiveColor = pillActiveColor,
            indicatorStyle = indicatorStyle,
            indicatorColor = indicatorColor,
            isInvertActive = isInvertActive,
            isHaloRingActive = isHaloRingActive,
            isAccentTintActive = isAccentTintActive,
            isCornerDotActive = isCornerDotActive,
            isBaseDashActive = isBaseDashActive,
            isMorphFillActive = isMorphFillActive,
            baseContentColor = baseContentColor
        )
    }

    fun formatColorModeLabel(mode: String?, customHex: String? = null): String {
        return when (mode) {
            StudioActiveColorMode.FOLLOW_PILL -> "Follow Pill"
            StudioActiveColorMode.THEME_ACCENT, "accent", null -> "Theme Accent"
            StudioActiveColorMode.ICE_BLUE -> "Ice Blue"
            StudioActiveColorMode.WHITE -> "White"
            StudioActiveColorMode.AMBER -> "Amber"
            StudioActiveColorMode.RED -> "Signal Red"
            StudioActiveColorMode.CUSTOM -> customHex?.takeIf { it.isNotBlank() }?.uppercase() ?: "Custom"
            else -> "Theme Accent"
        }
    }
}

/**
 * Renders overlay-based active state indicators ([CORNER_DOT] and [BASE_DASH])
 * inside either a pill disc container or a frameless action box.
 */
@Composable
fun BoxScope.StudioActiveOverlayIndicators(
    visuals: StudioActiveVisuals,
    pillShape: PillShape = PillShape.CIRCLE,
    containerSizeDp: Float = 36f,
    scaleFactor: Float = 1.0f
) {
    if (!visuals.isEffectiveActive) return

    if (visuals.isBaseDashActive) {
        val bottomPad = (if (visuals.hasPill) 2.8f else 3.0f) * scaleFactor
        val dashWidth = ((if (visuals.hasPill) 10.5f else 12.0f) * scaleFactor).coerceIn(5.0f, 14.0f)
        val dashHeight = (2.2f * scaleFactor).coerceIn(1.5f, 2.8f)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = bottomPad.coerceAtLeast(1.8f).dp)
                .width(dashWidth.dp)
                .height(dashHeight.dp)
                .clip(RoundedCornerShape((dashHeight / 2f).dp))
                .background(visuals.indicatorColor)
        )
    } else if (visuals.isCornerDotActive) {
        val insetDp = if (visuals.hasPill) {
            when (pillShape) {
                PillShape.CIRCLE, PillShape.STADIUM -> (containerSizeDp * 0.145f).coerceAtLeast(4.2f * scaleFactor)
                else -> (3.8f * scaleFactor).coerceAtLeast(2.5f)
            }
        } else {
            (4.0f * scaleFactor).coerceAtLeast(2.0f)
        }
        val dotSize = ((if (visuals.hasPill) 5.0f else 5.5f) * scaleFactor).coerceIn(3.0f, 6.5f)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = insetDp.dp, end = insetDp.dp)
                .size(dotSize.dp)
                .clip(CircleShape)
                .background(visuals.indicatorColor)
        )
    }
}
