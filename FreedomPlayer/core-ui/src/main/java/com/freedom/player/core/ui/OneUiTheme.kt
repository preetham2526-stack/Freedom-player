package com.freedom.player.core.ui

import androidx.compose.ui.graphics.Color

/**
 * Dedicated, un-themed color palette modeled directly after Samsung One UI Settings.
 * This decouples Settings completely from dynamic player/browser themes (Solarized, Emerald, OLED, etc.)
 * ensuring a consistent, luxurious, pure-black One UI look and feel.
 */
object OneUiTheme {
    // Canvas & Scaffolding
    val Canvas = Color(0xFF000000)               // Pure True Black canvas
    val CardIsland = Color(0xFF1C1C1E)           // One UI Charcoal Gray rounded island
    val CardPressed = Color(0xFF262629)          // Subtle touch ripple / pressed state
    val CardStroke = Color.Transparent           // Borderless cards
    val Divider = Color(0x1FFFFFFF)              // Hairline 0.8dp indented divider

    // Typography
    val TextPrimary = Color(0xFFFFFFFF)          // Crisp title text
    val TextSecondary = Color(0xFF8E8E93)        // Muted subtitle and description text
    val TextDisabled = Color(0xFF545458)

    // Accents & Controls
    val AccentBlue = Color(0xFF3E82F7)           // Signature One UI Electric Blue
    val AccentBlueMuted = Color(0x333E82F7)      // 20% alpha accent for highlights
    val SwitchOffTrack = Color(0xFF38383A)       // One UI switch inactive track
    val SwitchOnTrack = Color(0xFF3E82F7)        // One UI switch active track
    val SwitchThumb = Color(0xFFFFFFFF)          // Clean white switch knob

    // Icons
    val IconSquircle = Color(0xFF2C2C2E)         // 36dp squircle container background
    val IconGlyph = Color(0xFFFFFFFF)            // Monochrome glyph color
    val Chevron = Color(0xFF636366)              // Delicate right chevron (›)
    val SearchBarBackground = Color(0xFF1C1C1E)  // One UI search container
}

/**
 * Maps One UI color tokens to [FreedomColors] so that legacy or shared components
 * rendered inside Settings automatically inherit the One UI palette via CompositionLocalProvider.
 */
fun getOneUiFreedomColors(): FreedomColors {
    return FreedomColors(
        background = OneUiTheme.Canvas,
        surface = OneUiTheme.CardIsland,
        text = OneUiTheme.TextPrimary,
        textSecondary = OneUiTheme.TextSecondary,
        accent = OneUiTheme.AccentBlue,
        playerAccent = OneUiTheme.AccentBlue,
        folderColor = OneUiTheme.IconSquircle,
        volumeColor = OneUiTheme.AccentBlue,
        brightnessColor = OneUiTheme.AccentBlue,
        searchBarBackground = OneUiTheme.SearchBarBackground,
        navBarColor = OneUiTheme.Canvas,
        surfaceContainerLow = OneUiTheme.Canvas,
        surfaceContainer = OneUiTheme.CardIsland,
        surfaceContainerHigh = OneUiTheme.CardPressed,
        outlineVariant = OneUiTheme.Divider,
        onSurfaceVariant = OneUiTheme.TextSecondary
    )
}
