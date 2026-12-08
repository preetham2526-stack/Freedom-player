package com.freedom.player.core.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.freedom.player.core.data.*


/**
 * GNOME Libadwaita & Material 3 Expressive Design Tokens for Layout Studio.
 * Clean, tactile, matte surfaces with high typographic contrast and restrained accents.
 */
internal object StudioDesignTokens {
    // Solid Nova Launcher Architectural Surfaces (Flat, High-Legibility, Anti-Gloss)
    val Canvas = Color(0xFF0B0D0F)              // Deep Solid Obsidian Canvas
    val Surface1 = Color(0xFF14171A)            // Solid Flat Card, Sheet & TopBar Background
    val Surface2 = Color(0xFF1C2024)            // Solid Secondary Row & Tile Surface
    val Surface3 = Color(0xFF252B30)            // Interactive Chips, Segmented Buttons, Inputs
    val Surface4 = Color(0xFF323940)            // Focused Surface & Elevated Accents
    
    // Libadwaita @card_shade_color borders (12% and 20% crisp white hairlines)
    val Hairline = Color(0x1FFFFFFF)            // 12% Translucent White Stroke (Crisp 1dp Border)
    val HairlineStrong = Color(0x33FFFFFF)      // 20% Translucent White Stroke (Active Card Border)
    val HairlineFocus = Color(0xFF3584E4)       // GNOME Blue Focus Ring
    val BorderHairline = Hairline
    val HairlineStroke = 1.dp
    
    // High-Contrast Libadwaita & Material Expressive Typography (WCAG AAA)
    val InkPrimary = Color(0xFFFFFFFF)          // 100% Crisp White (@window_fg_color)
    val InkSecondary = Color(0xFFC0BFBC)        // Soft Silver (@dim_label_opacity / Zinc-300)
    val InkMuted = Color(0xFF8A8A93)            // Muted Steel (Zinc-400)
    val InkSubtle = Color(0xFF585862)           // Placeholder / Disabled (Zinc-600)
    val TextPrimary = InkPrimary
    val TextSecondary = InkMuted
    
    // Restrained Expressive & Libadwaita Accents
    val AccentPrimary = Color(0xFF3584E4)       // GNOME Blue / Expressive Azure
    val AccentYouTube = Color(0xFFFF0033)       // YouTube Crimson
    val AccentAmber = Color(0xFFF5C211)         // GNOME Gold (Adwaita Warning)
    val AccentSuccess = Color(0xFF2EC27E)       // GNOME Green (Adwaita Success)
    val AccentDanger = Color(0xFFE01B24)        // GNOME Red (Adwaita Destructive)
    
    val ScrimModalDim = Color(0xB8000000)       // 72% Dark Scrim
}

