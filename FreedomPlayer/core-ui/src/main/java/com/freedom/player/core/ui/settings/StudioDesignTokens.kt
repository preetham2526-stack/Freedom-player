package com.freedom.player.core.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.contrastTextOn

/**
 * Theme-adaptive Material 3 Expressive Design Tokens for Layout Studio.
 * Automatically adapts all Studio chrome, cards, sheets, and modals to the active
 * FreedomTheme (Light, Dark, Obsidian Gold, Plum, Emerald, Custom Accents, etc.)
 * while keeping PreviewStageCanvas dark so white/glass player controls preview accurately.
 */
internal object StudioDesignTokens {
    val Canvas: Color
        @Composable get() = LocalFreedomColors.current.background

    val Surface1: Color
        @Composable get() = LocalFreedomColors.current.surfaceContainer

    val Surface2: Color
        @Composable get() = LocalFreedomColors.current.surfaceContainerHigh

    val Surface3: Color
        @Composable get() = LocalFreedomColors.current.text.copy(alpha = 0.06f)

    val Surface4: Color
        @Composable get() = LocalFreedomColors.current.text.copy(alpha = 0.11f)

    val Hairline: Color
        @Composable get() = LocalFreedomColors.current.outlineVariant

    val HairlineStrong: Color
        @Composable get() = LocalFreedomColors.current.text.copy(alpha = 0.22f)

    val HairlineFocus: Color
        @Composable get() = LocalFreedomColors.current.accent

    val BorderHairline: Color
        @Composable get() = LocalFreedomColors.current.outlineVariant

    val HairlineStroke = 1.dp

    val InkPrimary: Color
        @Composable get() = LocalFreedomColors.current.text

    val InkSecondary: Color
        @Composable get() = LocalFreedomColors.current.text.copy(alpha = 0.80f)

    val InkMuted: Color
        @Composable get() = LocalFreedomColors.current.onSurfaceVariant

    val InkSubtle: Color
        @Composable get() = LocalFreedomColors.current.onSurfaceVariant.copy(alpha = 0.65f)

    val TextPrimary: Color
        @Composable get() = LocalFreedomColors.current.text

    val TextSecondary: Color
        @Composable get() = LocalFreedomColors.current.onSurfaceVariant

    val AccentPrimary: Color
        @Composable get() = LocalFreedomColors.current.accent

    val OnAccentPrimary: Color
        @Composable get() = contrastTextOn(LocalFreedomColors.current.accent)

    val AccentYouTube = Color(0xFFFF0033)
    val AccentAmber = Color(0xFFF5C211)
    val AccentSuccess = Color(0xFF2EC27E)
    val AccentDanger = FreedomPalette.DangerRed

    val ScrimModalDim = Color(0xB8000000)

    /** Dedicated dark cinema backdrop for the live player preview stage. */
    val PreviewStageCanvas = Color(0xFF0B0D0F)
}
