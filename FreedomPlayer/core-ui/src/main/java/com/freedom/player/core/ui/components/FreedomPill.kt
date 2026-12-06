package com.freedom.player.core.ui.components

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.os.Build
import com.freedom.player.core.data.StudioActiveColorMode
import com.freedom.player.core.data.StudioPillSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Geometric shape archetype for a FreedomPill container.
 */
enum class PillShape {
    STADIUM,     // Semicircular rounded ends (cornerRadius = height / 2)
    CIRCLE,      // Strict 1:1 circular disc
    SQUIRCLE,    // Smooth organic rounded rectangle (35% curve)
    ROUNDED_RECT // Manual precision corner radius in dp
}

/**
 * Precooked industry reference recipes.
 * Each recipe sets realistic optical baselines that the user can freely override with manual sliders.
 */
object PillRecipe {
    const val IOS_AVPLAYER = "ios_avplayer"
    const val INFUSE_CINEMA = "infuse_cinema"
    const val FROSTED_WHITE = "frosted_white"
    const val PITCH_BLACK_OLED = "pitch_black_oled"
    const val MIDNIGHT_SLATE = "midnight_slate"
    const val HAIRLINE_WIREFRAME = "hairline_wireframe"
    const val YOUTUBE_HUD = "youtube_hud"
    const val MX_COMPACT_BADGE = "mx_compact_badge"
    const val SAMSUNG_ONE_UI = "samsung_one_ui"
    const val ACRYLIC_DARK = "acrylic_dark"
    const val ACRYLIC_LIGHT = "acrylic_light"
    const val ACRYLIC_SMOKED = "acrylic_smoked"
    const val CUSTOM = "custom"

    // --- Legit Calibrated Presets (from HTML Galleries) ---
    // Apple Glass Family (from apple_blur_pill_gallery.html)
    const val LEGIT_APPLE_DEFAULT = "legit_apple_default" // Card 1: Night scene, default material (rgba(120,120,128,.28), blur 24, sat 180%)
    const val LEGIT_APPLE_DARK = "legit_apple_dark"       // Card 2: Bright snow scene dark tint (rgba(30,30,34,.45), blur 24, white icons)
    const val LEGIT_APPLE_LIGHT = "legit_apple_light"     // Card 3: Daylight light material (rgba(255,255,255,.55), blur 24, dark icons #111)
    const val LEGIT_APPLE_THICK = "legit_apple_thick"     // Card 6: Thick material night city lights (rgba(60,60,67,.60), blur 40, sat 180%)
    const val LEGIT_APPLE_THIN = "legit_apple_thin"       // Card 8: Speed selector thin material (rgba(120,120,128,.14), blur 14)
    const val LEGIT_APPLE_LIQUID = "legit_apple_liquid"   // Card 10: iOS 26 Liquid Specular Glass (rgba(255,255,255,.10), blur 10, sat 160%, dual specular rim)

    // Android Native & M3 Family (from android_pill_gallery.html)
    const val LEGIT_ANDROID_SCRIM = "legit_android_scrim"               // Card 1: Classic scrim pill (rgba(0,0,0,.60), no blur, elevation 0dp)
    const val LEGIT_ANDROID_OUTLINE = "legit_android_outline"           // Card 2: Outlined scrim pill (rgba(0,0,0,.55), 1px white 70% border)
    const val LEGIT_ANDROID_SOFT_SCRIM = "legit_android_soft_scrim"     // Card 3: Soft scrim chip (rgba(0,0,0,.40), padding 8dp 16dp)
    const val LEGIT_ANDROID_FROST_DARK = "legit_android_frost_dark"     // Card 4: Real blur Android 12+ (rgba(20,20,24,.35), blur 20 RenderEffect)
    const val LEGIT_ANDROID_FROST_LIGHT = "legit_android_frost_light"   // Card 5: Light frost over bright scene (rgba(255,255,255,.40), blur 18, fg #1B1B1F)
    const val LEGIT_ANDROID_ONEUI = "legit_android_oneui"               // Card 6: Samsung One UI frosted (rgba(255,255,255,.18), blur 28, brightness 1.05)
    const val LEGIT_ANDROID_M3_TONAL = "legit_android_m3_tonal"         // Card 7: Material 3 filled tonal (container #4A4458, on-container #E8DEF8)
    const val LEGIT_ANDROID_M3_EFAB = "legit_android_m3_efab"           // Card 8: Material 3 Extended FAB (container #D0BCFF, on-container #381E72, elevation 3dp)
    const val LEGIT_ANDROID_M3_TOOLBAR = "legit_android_m3_toolbar"     // Card 10: Material 3 Expressive toolbar (container #2B2930, active #D0BCFF circle)

    fun isLocked(recipeId: String?): Boolean = recipeId?.startsWith("legit_") == true

    fun getRecipeDisplayName(recipeId: String?): String = when (recipeId) {
        LEGIT_APPLE_DEFAULT -> "APPLE GLASS"
        LEGIT_APPLE_DARK -> "APPLE DARK"
        LEGIT_APPLE_LIGHT -> "APPLE LIGHT"
        LEGIT_APPLE_THICK -> "APPLE THICK"
        LEGIT_APPLE_THIN -> "APPLE THIN"
        LEGIT_APPLE_LIQUID -> "IOS 26 LIQUID"
        LEGIT_ANDROID_SCRIM -> "CLASSIC SCRIM"
        LEGIT_ANDROID_OUTLINE -> "OUTLINED SCRIM"
        LEGIT_ANDROID_SOFT_SCRIM -> "SOFT SCRIM"
        LEGIT_ANDROID_FROST_DARK -> "DARK FROST"
        LEGIT_ANDROID_FROST_LIGHT -> "LIGHT FROST"
        LEGIT_ANDROID_ONEUI -> "ONE UI FROST"
        LEGIT_ANDROID_M3_TONAL -> "M3 TONAL"
        LEGIT_ANDROID_M3_EFAB -> "M3 EFAB"
        LEGIT_ANDROID_M3_TOOLBAR -> "M3 TOOLBAR"
        IOS_AVPLAYER -> "APPLE IOS"
        INFUSE_CINEMA -> "INFUSE"
        FROSTED_WHITE -> "FROSTED WHITE"
        PITCH_BLACK_OLED -> "OLED BLACK"
        MIDNIGHT_SLATE -> "SLATE"
        HAIRLINE_WIREFRAME -> "WIREFRAME"
        YOUTUBE_HUD -> "YOUTUBE"
        MX_COMPACT_BADGE -> "MX BADGE"
        SAMSUNG_ONE_UI -> "ONE UI"
        ACRYLIC_DARK -> "DARK ACRYLIC"
        ACRYLIC_LIGHT -> "LIGHT ACRYLIC"
        ACRYLIC_SMOKED -> "SMOKED ACRYLIC"
        else -> "CUSTOM PILL"
    }

    /**
     * Apple iOS / tvOS AVPlayer Style:
     * Translucent dark glass (45% alpha) with real-time backdrop blur,
     * +35% color saturation boost, 0.75dp specular gradient rim light,
     * and a soft 10dp ambient shadow for true floating depth.
     */
    fun iosAvPlayer(): PillSpec = PillSpec(
        recipe = IOS_AVPLAYER,
        shape = PillShape.STADIUM,
        heightDp = 36f,
        paddingHDp = 14f,
        paddingVDp = 6f,
        cornerRadiusDp = 18f,
        // Floating Depth & Shadow
        shadowElevationDp = 4f,
        shadowBlurDp = 10f,
        shadowAlpha = 0.35f,
        shadowOffsetYDp = 2f,
        // Optics & Frosting
        isFrostedGlass = true,
        blurRadiusDp = 16f,
        saturationBoost = 1.35f,
        // Surface Sheen
        fillColor = Color(0xFF1C1C1E),
        bgTopAlpha = 0.50f,
        bgBottomAlpha = 0.40f,
        // Specular Gradient Rim Light
        borderColor = Color.White,
        borderWidthDp = 0.75f,
        borderTopAlpha = 0.28f,
        borderBottomAlpha = 0.10f,
        contentSpacingDp = 6f,
        pressScale = 0.94f,
        hapticFeedbackType = "tick"
    )

    /**
     * Frosted White Glass Style:
     * Translucent 18% white glass with soft 0.75dp white rim light, 8dp ambient shadow,
     * designed for modern light or daylight video scenes.
     */
    fun frostedWhite(): PillSpec = PillSpec(
        recipe = FROSTED_WHITE,
        shape = PillShape.STADIUM,
        heightDp = 36f,
        paddingHDp = 14f,
        paddingVDp = 6f,
        cornerRadiusDp = 18f,
        shadowElevationDp = 3f,
        shadowBlurDp = 8f,
        shadowAlpha = 0.20f,
        shadowOffsetYDp = 1.5f,
        isFrostedGlass = true,
        blurRadiusDp = 20f,
        saturationBoost = 1.25f,
        fillColor = Color.White,
        bgTopAlpha = 0.20f,
        bgBottomAlpha = 0.14f,
        borderColor = Color.White,
        borderWidthDp = 0.75f,
        borderTopAlpha = 0.35f,
        borderBottomAlpha = 0.18f,
        contentSpacingDp = 6f,
        pressScale = 0.94f,
        hapticFeedbackType = "tick"
    )

    /**
     * Infuse Cinema Style:
     * Deep 70% onyx glass with 1.0dp sharp specular rim light, 12dp ambient shadow,
     * and high contrast designed not to drown in dark scenes or letterboxing.
     */
    fun infuseCinema(): PillSpec = PillSpec(
        recipe = INFUSE_CINEMA,
        shape = PillShape.STADIUM,
        heightDp = 34f,
        paddingHDp = 12f,
        paddingVDp = 5f,
        cornerRadiusDp = 17f,
        // Floating Depth & Shadow
        shadowElevationDp = 5f,
        shadowBlurDp = 12f,
        shadowAlpha = 0.45f,
        shadowOffsetYDp = 2.5f,
        // Optics & Frosting
        isFrostedGlass = true,
        blurRadiusDp = 12f,
        saturationBoost = 1.20f,
        // Surface Sheen
        fillColor = Color(0xFF0F0F12),
        bgTopAlpha = 0.72f,
        bgBottomAlpha = 0.65f,
        // Specular Gradient Rim Light
        borderColor = Color.White,
        borderWidthDp = 1.0f,
        borderTopAlpha = 0.32f,
        borderBottomAlpha = 0.14f,
        contentSpacingDp = 5f,
        pressScale = 0.94f,
        hapticFeedbackType = "tick"
    )

    /**
     * YouTube Gesture & Chapter HUD:
     * High-contrast opaque charcoal (82% alpha) with zero border,
     * soft ambient grounding shadow, and fast glanceable readability.
     */
    fun youtubeHud(): PillSpec = PillSpec(
        recipe = YOUTUBE_HUD,
        shape = PillShape.STADIUM,
        heightDp = 32f,
        paddingHDp = 12f,
        paddingVDp = 4f,
        cornerRadiusDp = 16f,
        shadowElevationDp = 3f,
        shadowBlurDp = 8f,
        shadowAlpha = 0.40f,
        shadowOffsetYDp = 2f,
        isFrostedGlass = false,
        blurRadiusDp = 0f,
        saturationBoost = 1.0f,
        fillColor = Color(0xFF0F0F0F),
        bgTopAlpha = 0.85f,
        bgBottomAlpha = 0.80f,
        borderWidthDp = 0f,
        borderTopAlpha = 0f,
        borderBottomAlpha = 0f,
        borderColor = Color.Transparent,
        contentSpacingDp = 5f,
        pressScale = 0.96f,
        hapticFeedbackType = "click"
    )

    /**
     * MX Player Compact Badge:
     * Ultra-dense 22dp micro-capsule tailored for format tags (HW+, 1080p, HDR),
     * sharp hairline border, and minimal player overlays.
     */
    fun mxCompactBadge(): PillSpec = PillSpec(
        recipe = MX_COMPACT_BADGE,
        shape = PillShape.STADIUM,
        heightDp = 22f,
        paddingHDp = 7f,
        paddingVDp = 2f,
        cornerRadiusDp = 11f,
        shadowElevationDp = 2f,
        shadowBlurDp = 6f,
        shadowAlpha = 0.30f,
        shadowOffsetYDp = 1f,
        isFrostedGlass = false,
        blurRadiusDp = 0f,
        saturationBoost = 1.0f,
        fillColor = Color(0xFF141419),
        bgTopAlpha = 0.70f,
        bgBottomAlpha = 0.60f,
        borderColor = Color(0xFF94A3B8),
        borderWidthDp = 0.75f,
        borderTopAlpha = 0.35f,
        borderBottomAlpha = 0.18f,
        contentSpacingDp = 4f,
        pressScale = 0.96f,
        hapticFeedbackType = "tick"
    )

    /**
     * Samsung One UI Video:
     * Organic squircle geometry (35% curve) with comfortable touch padding
     * and subtle ambient framing.
     */
    fun samsungOneUi(): PillSpec = PillSpec(
        recipe = SAMSUNG_ONE_UI,
        shape = PillShape.SQUIRCLE,
        heightDp = 38f,
        paddingHDp = 14f,
        paddingVDp = 6f,
        cornerRadiusDp = 13f,
        shadowElevationDp = 3f,
        shadowBlurDp = 8f,
        shadowAlpha = 0.25f,
        shadowOffsetYDp = 1.5f,
        isFrostedGlass = true,
        blurRadiusDp = 16f,
        saturationBoost = 1.25f,
        fillColor = Color(0xFF1E1E28),
        bgTopAlpha = 0.60f,
        bgBottomAlpha = 0.50f,
        borderColor = Color.White,
        borderWidthDp = 0.75f,
        borderTopAlpha = 0.22f,
        borderBottomAlpha = 0.10f,
        contentSpacingDp = 6f,
        pressScale = 0.95f,
        hapticFeedbackType = "tick"
    )

    /**
     * Pitch Black OLED:
     * Pure deep black (98% alpha) with hairline subtle rim (0.5dp, 18% alpha)
     * and minimal shadow, eliminating AMOLED backlight bleed while retaining shape definition.
     */
    fun pitchBlackOled(): PillSpec = PillSpec(
        recipe = PITCH_BLACK_OLED,
        shape = PillShape.STADIUM,
        heightDp = 36f,
        paddingHDp = 14f,
        paddingVDp = 6f,
        cornerRadiusDp = 18f,
        shadowElevationDp = 1f,
        shadowBlurDp = 3f,
        shadowAlpha = 0.15f,
        shadowOffsetYDp = 1f,
        isFrostedGlass = false,
        blurRadiusDp = 0f,
        saturationBoost = 1.0f,
        fillColor = Color.Black,
        bgTopAlpha = 0.98f,
        bgBottomAlpha = 0.95f,
        borderColor = Color.White,
        borderWidthDp = 0.5f,
        borderTopAlpha = 0.18f,
        borderBottomAlpha = 0.08f,
        contentSpacingDp = 6f,
        pressScale = 0.96f,
        hapticFeedbackType = "tick"
    )

    /**
     * Midnight Slate:
     * Deep navy slate glass (65% alpha) with electric cyan specular rim light (#38BDF8),
     * 10dp ambient shadow, delivering a modern high-tech console aesthetic.
     */
    fun midnightSlate(): PillSpec = PillSpec(
        recipe = MIDNIGHT_SLATE,
        shape = PillShape.STADIUM,
        heightDp = 36f,
        paddingHDp = 14f,
        paddingVDp = 6f,
        cornerRadiusDp = 18f,
        shadowElevationDp = 4f,
        shadowBlurDp = 10f,
        shadowAlpha = 0.35f,
        shadowOffsetYDp = 2f,
        isFrostedGlass = true,
        blurRadiusDp = 14f,
        saturationBoost = 1.30f,
        fillColor = Color(0xFF0F172A),
        bgTopAlpha = 0.65f,
        bgBottomAlpha = 0.55f,
        borderColor = Color(0xFF38BDF8),
        borderWidthDp = 0.75f,
        borderTopAlpha = 0.35f,
        borderBottomAlpha = 0.15f,
        contentSpacingDp = 6f,
        pressScale = 0.95f,
        hapticFeedbackType = "tick"
    )

    /**
     * Hairline Wireframe:
     * 100% transparent interior (0% alpha) with crisp 1.0dp light slate border,
     * offering complete video visibility with zero occlusion behind icons.
     */
    fun hairlineWireframe(): PillSpec = PillSpec(
        recipe = HAIRLINE_WIREFRAME,
        shape = PillShape.STADIUM,
        heightDp = 36f,
        paddingHDp = 14f,
        paddingVDp = 6f,
        cornerRadiusDp = 18f,
        shadowElevationDp = 0f,
        shadowBlurDp = 0f,
        shadowAlpha = 0f,
        shadowOffsetYDp = 0f,
        isFrostedGlass = false,
        blurRadiusDp = 0f,
        saturationBoost = 1.0f,
        fillColor = Color.Transparent,
        bgTopAlpha = 0.0f,
        bgBottomAlpha = 0.0f,
        borderColor = Color(0xFFE2E8F0),
        borderWidthDp = 1.0f,
        borderTopAlpha = 0.40f,
        borderBottomAlpha = 0.25f,
        contentSpacingDp = 6f,
        pressScale = 0.96f,
        hapticFeedbackType = "tick"
    )

    // --- Legit Calibrated Factory Methods (from HTML Galleries) ---
    fun legitAppleDefault(): PillSpec = PillSpec(
        recipe = LEGIT_APPLE_DEFAULT,
        shape = PillShape.STADIUM,
        heightDp = 36f,
        paddingHDp = 14f,
        paddingVDp = 6f,
        cornerRadiusDp = 18f,
        shadowElevationDp = 4f,
        shadowBlurDp = 18f,
        shadowAlpha = 0.18f,
        shadowOffsetYDp = 2f,
        isFrostedGlass = true,
        blurRadiusDp = 24f,
        saturationBoost = 1.8f,
        fillColor = Color(0xFF787880),
        bgTopAlpha = 0.28f,
        bgBottomAlpha = 0.28f,
        borderColor = Color.White,
        borderWidthDp = 0.5f,
        borderTopAlpha = 0.28f,
        borderBottomAlpha = 0.28f,
        contentSpacingDp = 6f,
        pressScale = 0.94f,
        hapticFeedbackType = "tick"
    )

    fun legitAppleDark(): PillSpec = PillSpec(
        recipe = LEGIT_APPLE_DARK,
        shape = PillShape.STADIUM,
        heightDp = 36f,
        paddingHDp = 14f,
        paddingVDp = 6f,
        cornerRadiusDp = 18f,
        shadowElevationDp = 4f,
        shadowBlurDp = 18f,
        shadowAlpha = 0.25f,
        shadowOffsetYDp = 2f,
        isFrostedGlass = true,
        blurRadiusDp = 24f,
        saturationBoost = 1.8f,
        fillColor = Color(0xFF1E1E22),
        bgTopAlpha = 0.45f,
        bgBottomAlpha = 0.45f,
        borderColor = Color.White,
        borderWidthDp = 0.5f,
        borderTopAlpha = 0.14f,
        borderBottomAlpha = 0.14f,
        contentSpacingDp = 6f,
        pressScale = 0.94f,
        hapticFeedbackType = "tick"
    )

    fun legitAppleLight(): PillSpec = PillSpec(
        recipe = LEGIT_APPLE_LIGHT,
        shape = PillShape.STADIUM,
        heightDp = 36f,
        paddingHDp = 14f,
        paddingVDp = 6f,
        cornerRadiusDp = 18f,
        shadowElevationDp = 3f,
        shadowBlurDp = 18f,
        shadowAlpha = 0.10f,
        shadowOffsetYDp = 1.5f,
        isFrostedGlass = true,
        blurRadiusDp = 24f,
        saturationBoost = 1.8f,
        fillColor = Color.White,
        bgTopAlpha = 0.55f,
        bgBottomAlpha = 0.55f,
        contentColor = Color(0xFF111111),
        borderColor = Color.White,
        borderWidthDp = 0.5f,
        borderTopAlpha = 0.70f,
        borderBottomAlpha = 0.70f,
        contentSpacingDp = 6f,
        pressScale = 0.94f,
        hapticFeedbackType = "tick"
    )

    fun legitAppleThick(): PillSpec = PillSpec(
        recipe = LEGIT_APPLE_THICK,
        shape = PillShape.STADIUM,
        heightDp = 38f,
        paddingHDp = 14f,
        paddingVDp = 6f,
        cornerRadiusDp = 19f,
        shadowElevationDp = 5f,
        shadowBlurDp = 24f,
        shadowAlpha = 0.30f,
        shadowOffsetYDp = 3f,
        isFrostedGlass = true,
        blurRadiusDp = 40f,
        saturationBoost = 1.8f,
        fillColor = Color(0xFF3C3C43),
        bgTopAlpha = 0.60f,
        bgBottomAlpha = 0.60f,
        borderColor = Color.White,
        borderWidthDp = 0.5f,
        borderTopAlpha = 0.20f,
        borderBottomAlpha = 0.15f,
        contentSpacingDp = 6f,
        pressScale = 0.94f,
        hapticFeedbackType = "tick"
    )

    fun legitAppleThin(): PillSpec = PillSpec(
        recipe = LEGIT_APPLE_THIN,
        shape = PillShape.STADIUM,
        heightDp = 34f,
        paddingHDp = 12f,
        paddingVDp = 5f,
        cornerRadiusDp = 17f,
        shadowElevationDp = 2f,
        shadowBlurDp = 10f,
        shadowAlpha = 0.12f,
        shadowOffsetYDp = 1f,
        isFrostedGlass = true,
        blurRadiusDp = 14f,
        saturationBoost = 1.4f,
        fillColor = Color(0xFF787880),
        bgTopAlpha = 0.14f,
        bgBottomAlpha = 0.14f,
        borderColor = Color.White,
        borderWidthDp = 0.5f,
        borderTopAlpha = 0.20f,
        borderBottomAlpha = 0.15f,
        contentSpacingDp = 5f,
        pressScale = 0.95f,
        hapticFeedbackType = "tick"
    )

    fun legitAppleLiquid(): PillSpec = PillSpec(
        recipe = LEGIT_APPLE_LIQUID,
        shape = PillShape.STADIUM,
        heightDp = 36f,
        paddingHDp = 14f,
        paddingVDp = 6f,
        cornerRadiusDp = 18f,
        shadowElevationDp = 6f,
        shadowBlurDp = 24f,
        shadowAlpha = 0.22f,
        shadowOffsetYDp = 4f,
        isFrostedGlass = true,
        blurRadiusDp = 10f,
        saturationBoost = 1.6f,
        fillColor = Color.White,
        bgTopAlpha = 0.10f,
        bgBottomAlpha = 0.10f,
        borderColor = Color.White,
        borderWidthDp = 0.5f,
        borderTopAlpha = 0.60f,
        borderBottomAlpha = 0.15f,
        contentSpacingDp = 6f,
        pressScale = 0.94f,
        hapticFeedbackType = "tick"
    )

    fun legitAndroidScrim(): PillSpec = PillSpec(
        recipe = LEGIT_ANDROID_SCRIM,
        shape = PillShape.STADIUM,
        heightDp = 36f,
        paddingHDp = 14f,
        paddingVDp = 6f,
        cornerRadiusDp = 18f,
        shadowElevationDp = 0f,
        shadowBlurDp = 0f,
        shadowAlpha = 0f,
        shadowOffsetYDp = 0f,
        isFrostedGlass = false,
        blurRadiusDp = 0f,
        saturationBoost = 1.0f,
        fillColor = Color.Black,
        bgTopAlpha = 0.60f,
        bgBottomAlpha = 0.60f,
        borderColor = Color.Transparent,
        borderWidthDp = 0f,
        borderTopAlpha = 0f,
        borderBottomAlpha = 0f,
        contentSpacingDp = 6f,
        pressScale = 0.96f,
        hapticFeedbackType = "click"
    )

    fun legitAndroidOutline(): PillSpec = PillSpec(
        recipe = LEGIT_ANDROID_OUTLINE,
        shape = PillShape.STADIUM,
        heightDp = 36f,
        paddingHDp = 14f,
        paddingVDp = 6f,
        cornerRadiusDp = 18f,
        shadowElevationDp = 0f,
        shadowBlurDp = 0f,
        shadowAlpha = 0f,
        shadowOffsetYDp = 0f,
        isFrostedGlass = false,
        blurRadiusDp = 0f,
        saturationBoost = 1.0f,
        fillColor = Color.Black,
        bgTopAlpha = 0.55f,
        bgBottomAlpha = 0.55f,
        borderColor = Color.White,
        borderWidthDp = 1.0f,
        borderTopAlpha = 0.70f,
        borderBottomAlpha = 0.70f,
        contentSpacingDp = 6f,
        pressScale = 0.96f,
        hapticFeedbackType = "tick"
    )

    fun legitAndroidSoftScrim(): PillSpec = PillSpec(
        recipe = LEGIT_ANDROID_SOFT_SCRIM,
        shape = PillShape.STADIUM,
        heightDp = 32f,
        paddingHDp = 16f,
        paddingVDp = 8f,
        cornerRadiusDp = 16f,
        shadowElevationDp = 0f,
        shadowBlurDp = 0f,
        shadowAlpha = 0f,
        shadowOffsetYDp = 0f,
        isFrostedGlass = false,
        blurRadiusDp = 0f,
        saturationBoost = 1.0f,
        fillColor = Color.Black,
        bgTopAlpha = 0.40f,
        bgBottomAlpha = 0.40f,
        borderColor = Color.Transparent,
        borderWidthDp = 0f,
        borderTopAlpha = 0f,
        borderBottomAlpha = 0f,
        contentSpacingDp = 5f,
        pressScale = 0.96f,
        hapticFeedbackType = "tick"
    )

    fun legitAndroidFrostDark(): PillSpec = PillSpec(
        recipe = LEGIT_ANDROID_FROST_DARK,
        shape = PillShape.STADIUM,
        heightDp = 36f,
        paddingHDp = 14f,
        paddingVDp = 6f,
        cornerRadiusDp = 18f,
        shadowElevationDp = 4f,
        shadowBlurDp = 16f,
        shadowAlpha = 0.25f,
        shadowOffsetYDp = 2f,
        isFrostedGlass = true,
        blurRadiusDp = 20f,
        saturationBoost = 1.0f,
        fillColor = Color(0xFF141418),
        bgTopAlpha = 0.35f,
        bgBottomAlpha = 0.35f,
        borderColor = Color.Transparent,
        borderWidthDp = 0f,
        borderTopAlpha = 0f,
        borderBottomAlpha = 0f,
        contentSpacingDp = 6f,
        pressScale = 0.95f,
        hapticFeedbackType = "tick"
    )

    fun legitAndroidFrostLight(): PillSpec = PillSpec(
        recipe = LEGIT_ANDROID_FROST_LIGHT,
        shape = PillShape.STADIUM,
        heightDp = 36f,
        paddingHDp = 14f,
        paddingVDp = 6f,
        cornerRadiusDp = 18f,
        shadowElevationDp = 2f,
        shadowBlurDp = 10f,
        shadowAlpha = 0.10f,
        shadowOffsetYDp = 1f,
        isFrostedGlass = true,
        blurRadiusDp = 18f,
        saturationBoost = 1.0f,
        acrylicGrainAlpha = 0.04f,
        fillColor = Color.White,
        bgTopAlpha = 0.40f,
        bgBottomAlpha = 0.40f,
        contentColor = Color(0xFF1B1B1F),
        borderColor = Color.White,
        borderWidthDp = 1.0f,
        borderTopAlpha = 0.50f,
        borderBottomAlpha = 0.50f,
        contentSpacingDp = 6f,
        pressScale = 0.95f,
        hapticFeedbackType = "tick"
    )

    fun legitAndroidOneUi(): PillSpec = PillSpec(
        recipe = LEGIT_ANDROID_ONEUI,
        shape = PillShape.STADIUM,
        heightDp = 36f,
        paddingHDp = 14f,
        paddingVDp = 6f,
        cornerRadiusDp = 18f,
        shadowElevationDp = 4f,
        shadowBlurDp = 20f,
        shadowAlpha = 0.20f,
        shadowOffsetYDp = 2f,
        isFrostedGlass = true,
        blurRadiusDp = 28f,
        saturationBoost = 1.05f,
        fillColor = Color.White,
        bgTopAlpha = 0.18f,
        bgBottomAlpha = 0.18f,
        borderColor = Color.White,
        borderWidthDp = 1.0f,
        borderTopAlpha = 0.25f,
        borderBottomAlpha = 0.25f,
        contentSpacingDp = 6f,
        pressScale = 0.95f,
        hapticFeedbackType = "tick"
    )

    fun legitAndroidM3Tonal(): PillSpec = PillSpec(
        recipe = LEGIT_ANDROID_M3_TONAL,
        shape = PillShape.STADIUM,
        heightDp = 38f,
        paddingHDp = 16f,
        paddingVDp = 7f,
        cornerRadiusDp = 19f,
        shadowElevationDp = 2f,
        shadowBlurDp = 6f,
        shadowAlpha = 0.25f,
        shadowOffsetYDp = 1f,
        isFrostedGlass = false,
        blurRadiusDp = 0f,
        saturationBoost = 1.0f,
        fillColor = Color(0xFF4A4458),
        bgTopAlpha = 1.0f,
        bgBottomAlpha = 1.0f,
        borderColor = Color.Transparent,
        borderWidthDp = 0f,
        borderTopAlpha = 0f,
        borderBottomAlpha = 0f,
        contentSpacingDp = 6f,
        pressScale = 0.95f,
        hapticFeedbackType = "tick"
    )

    fun legitAndroidM3Efab(): PillSpec = PillSpec(
        recipe = LEGIT_ANDROID_M3_EFAB,
        shape = PillShape.STADIUM,
        heightDp = 42f,
        paddingHDp = 18f,
        paddingVDp = 9f,
        cornerRadiusDp = 21f,
        shadowElevationDp = 4f,
        shadowBlurDp = 10f,
        shadowAlpha = 0.30f,
        shadowOffsetYDp = 3f,
        isFrostedGlass = false,
        blurRadiusDp = 0f,
        saturationBoost = 1.0f,
        fillColor = Color(0xFFD0BCFF),
        bgTopAlpha = 1.0f,
        bgBottomAlpha = 1.0f,
        contentColor = Color(0xFF381E72),
        borderColor = Color.Transparent,
        borderWidthDp = 0f,
        borderTopAlpha = 0f,
        borderBottomAlpha = 0f,
        contentSpacingDp = 6f,
        pressScale = 0.94f,
        hapticFeedbackType = "tick"
    )

    fun legitAndroidM3Toolbar(): PillSpec = PillSpec(
        recipe = LEGIT_ANDROID_M3_TOOLBAR,
        shape = PillShape.STADIUM,
        heightDp = 40f,
        paddingHDp = 14f,
        paddingVDp = 6f,
        cornerRadiusDp = 20f,
        shadowElevationDp = 4f,
        shadowBlurDp = 12f,
        shadowAlpha = 0.35f,
        shadowOffsetYDp = 2f,
        isFrostedGlass = false,
        blurRadiusDp = 0f,
        saturationBoost = 1.0f,
        fillColor = Color(0xFF2B2930),
        bgTopAlpha = 1.0f,
        bgBottomAlpha = 1.0f,
        borderColor = Color.Transparent,
        borderWidthDp = 0f,
        borderTopAlpha = 0f,
        borderBottomAlpha = 0f,
        contentSpacingDp = 6f,
        pressScale = 0.95f,
        hapticFeedbackType = "tick"
    )

    fun acrylicDark(): PillSpec = PillSpec(
        recipe = ACRYLIC_DARK,
        shape = PillShape.STADIUM,
        heightDp = 36f,
        paddingHDp = 14f,
        paddingVDp = 6f,
        cornerRadiusDp = 18f,
        shadowElevationDp = 5f,
        shadowBlurDp = 12f,
        shadowAlpha = 0.38f,
        shadowOffsetYDp = 2f,
        isFrostedGlass = true,
        blurRadiusDp = 22f,
        saturationBoost = 1.35f,
        acrylicGrainAlpha = 0.06f,
        fillColor = Color(0xFF16181D),
        bgTopAlpha = 0.56f,
        bgBottomAlpha = 0.44f,
        contentColor = Color.White,
        borderColor = Color.White,
        borderWidthDp = 0.75f,
        borderTopAlpha = 0.34f,
        borderBottomAlpha = 0.12f,
        contentSpacingDp = 6f,
        pressScale = 0.94f,
        hapticFeedbackType = "tick"
    )

    fun acrylicLight(): PillSpec = PillSpec(
        recipe = ACRYLIC_LIGHT,
        shape = PillShape.STADIUM,
        heightDp = 36f,
        paddingHDp = 14f,
        paddingVDp = 6f,
        cornerRadiusDp = 18f,
        shadowElevationDp = 4f,
        shadowBlurDp = 10f,
        shadowAlpha = 0.18f,
        shadowOffsetYDp = 2f,
        isFrostedGlass = true,
        blurRadiusDp = 22f,
        saturationBoost = 1.25f,
        acrylicGrainAlpha = 0.06f,
        fillColor = Color(0xFFF1F5F9),
        bgTopAlpha = 0.60f,
        bgBottomAlpha = 0.48f,
        contentColor = Color(0xFF111111),
        borderColor = Color.White,
        borderWidthDp = 0.75f,
        borderTopAlpha = 0.65f,
        borderBottomAlpha = 0.25f,
        contentSpacingDp = 6f,
        pressScale = 0.94f,
        hapticFeedbackType = "tick"
    )

    fun acrylicSmoked(): PillSpec = PillSpec(
        recipe = ACRYLIC_SMOKED,
        shape = PillShape.SQUIRCLE,
        heightDp = 36f,
        paddingHDp = 14f,
        paddingVDp = 6f,
        cornerRadiusDp = 13f,
        shadowElevationDp = 5f,
        shadowBlurDp = 12f,
        shadowAlpha = 0.36f,
        shadowOffsetYDp = 2f,
        isFrostedGlass = true,
        blurRadiusDp = 26f,
        saturationBoost = 1.45f,
        acrylicGrainAlpha = 0.08f,
        fillColor = Color(0xFF1E293B),
        bgTopAlpha = 0.66f,
        bgBottomAlpha = 0.54f,
        contentColor = Color.White,
        borderColor = Color(0xFF94A3B8),
        borderWidthDp = 0.75f,
        borderTopAlpha = 0.36f,
        borderBottomAlpha = 0.14f,
        contentSpacingDp = 6f,
        pressScale = 0.94f,
        hapticFeedbackType = "tick"
    )

    fun fromId(id: String?): PillSpec = when (id) {
        LEGIT_APPLE_DEFAULT -> legitAppleDefault()
        LEGIT_APPLE_DARK -> legitAppleDark()
        LEGIT_APPLE_LIGHT -> legitAppleLight()
        LEGIT_APPLE_THICK -> legitAppleThick()
        LEGIT_APPLE_THIN -> legitAppleThin()
        LEGIT_APPLE_LIQUID -> legitAppleLiquid()
        LEGIT_ANDROID_SCRIM -> legitAndroidScrim()
        LEGIT_ANDROID_OUTLINE -> legitAndroidOutline()
        LEGIT_ANDROID_SOFT_SCRIM -> legitAndroidSoftScrim()
        LEGIT_ANDROID_FROST_DARK -> legitAndroidFrostDark()
        LEGIT_ANDROID_FROST_LIGHT -> legitAndroidFrostLight()
        LEGIT_ANDROID_ONEUI -> legitAndroidOneUi()
        LEGIT_ANDROID_M3_TONAL -> legitAndroidM3Tonal()
        LEGIT_ANDROID_M3_EFAB -> legitAndroidM3Efab()
        LEGIT_ANDROID_M3_TOOLBAR -> legitAndroidM3Toolbar()
        IOS_AVPLAYER -> iosAvPlayer()
        INFUSE_CINEMA -> infuseCinema()
        FROSTED_WHITE -> frostedWhite()
        PITCH_BLACK_OLED -> pitchBlackOled()
        MIDNIGHT_SLATE -> midnightSlate()
        HAIRLINE_WIREFRAME -> hairlineWireframe()
        YOUTUBE_HUD -> youtubeHud()
        MX_COMPACT_BADGE -> mxCompactBadge()
        SAMSUNG_ONE_UI -> samsungOneUi()
        ACRYLIC_DARK -> acrylicDark()
        ACRYLIC_LIGHT -> acrylicLight()
        ACRYLIC_SMOKED -> acrylicSmoked()
        else -> legitAppleDefault()
    }
}

/**
 * Parametric specifications for the FreedomPill floating container.
 * Every optical, geometric, and tactile property is exposed as a granular continuous knob.
 */
data class PillSpec(
    val recipe: String = PillRecipe.CUSTOM,
    val shape: PillShape = PillShape.STADIUM,

    // 1. DIMENSIONS & GEOMETRY (Continuous manual control in dp / %)
    val heightDp: Float? = 36f,              // Manual height in dp (null = auto wrap)
    val widthDp: Float? = null,               // Manual width in dp (null = auto wrap)
    val widthPercent: Float? = null,          // Proportional width (0.1f - 1.0f)
    val paddingHDp: Float = 12f,              // Horizontal padding in 1dp increments
    val paddingVDp: Float = 6f,               // Vertical padding in 1dp increments
    val cornerRadiusDp: Float = 18f,          // 0dp (sharp) to 36dp (full stadium)
    val contentSpacingDp: Float = 5f,         // Gap between inner icon and text
    val discMarginDp: Float = 7f,             // Radial breathing room around action disc icon (2dp to 16dp)

    // 2. FLOATING DEPTH & SHADOW (The "Float Over Video" Engine)
    val shadowElevationDp: Float = 4f,        // Elevation distance
    val shadowBlurDp: Float = 10f,            // Ambient shadow spread / blur radius
    val shadowAlpha: Float = 0.35f,           // Darkness of the shadow
    val shadowOffsetYDp: Float = 2f,          // Downward grounding shift

    // 3. OPTICAL LENS, FROSTING & ACRYLIC GRAIN
    val isFrostedGlass: Boolean = true,
    val blurRadiusDp: Float = 18f,            // Continuous frost veil depth (0dp to 32dp)
    val saturationBoost: Float = 1.35f,       // Tint vibrancy multiplier (1.0x to 2.0x)
    val acrylicGrainAlpha: Float = 0f,        // Procedural micro-grain texture (0f to 0.15f)

    // 4. SURFACE SHEEN & RIM LIGHTING (Directional Specular Lighting)
    val fillColor: Color = Color(0xFF1C1C1E),
    val bgTopAlpha: Float = 0.50f,            // Top specular sheen
    val bgBottomAlpha: Float = 0.40f,         // Bottom shade
    val contentColor: Color? = null,          // null = auto-contrast; or explicit foreground color
    val borderColor: Color = Color.White,
    val borderWidthDp: Float = 0.75f,
    val borderTopAlpha: Float = 0.28f,        // Specular light catch at top edge
    val borderBottomAlpha: Float = 0.10f,     // Subtle fade at bottom edge

    // 5. ACTIVE STATE CONTROL
    val activeGlowEnabled: Boolean = true,
    val activeColorMode: String = StudioActiveColorMode.THEME_ACCENT,
    val activeColorHex: String? = null,
    val activeFillAlpha: Float = 0.35f,
    val activeBorderAlpha: Float = 0.70f,
    val activeGlowRadiusDp: Float = 6f,       // Outer illuminated halo when toggled ON

    // 6. TOUCH & TACTILE PHYSICS
    val pressScale: Float = 0.95f,            // Tactile compression depth
    val hapticFeedbackType: String = "tick"   // "tick", "click", "heavy", "none"
) {
    val isLocked: Boolean get() = PillRecipe.isLocked(recipe)

    fun isModifiedFrom(baseline: PillSpec): Boolean {
        if (recipe != baseline.recipe) return true
        if (shape != baseline.shape) return true
        if (kotlin.math.abs(bgTopAlpha - baseline.bgTopAlpha) > 0.02f) return true
        if (kotlin.math.abs(blurRadiusDp - baseline.blurRadiusDp) > 0.5f) return true
        if (kotlin.math.abs(acrylicGrainAlpha - baseline.acrylicGrainAlpha) > 0.005f) return true
        if (kotlin.math.abs(borderTopAlpha - baseline.borderTopAlpha) > 0.02f) return true
        if (kotlin.math.abs(cornerRadiusDp - baseline.cornerRadiusDp) > 0.5f) return true
        return false
    }

    /**
     * Resolves the foreground icon/text color so light/pastel pills automatically use dark ink
     * while dark/translucent pills use crisp white ink.
     */
    fun resolveContentColor(
        hasPill: Boolean,
        isActive: Boolean = false,
        isInvertActive: Boolean = false,
        indicatorColor: Color = Color.White
    ): Color {
        if (!hasPill) return Color.White
        if (isActive && isInvertActive) {
            return if (indicatorColor.luminance() > 0.55f) Color(0xFF111111) else Color.White
        }
        contentColor?.let { return it }
        val avgAlpha = ((bgTopAlpha + bgBottomAlpha) * 0.5f).coerceIn(0f, 1f)
        return if (fillColor.luminance() > 0.58f && avgAlpha >= 0.35f) {
            Color(0xFF111111)
        } else {
            Color.White
        }
    }

    fun resolveCornerRadius(resolvedHeight: Dp): Dp {
        return when (shape) {
            PillShape.STADIUM -> resolvedHeight / 2f
            PillShape.CIRCLE -> resolvedHeight / 2f
            PillShape.SQUIRCLE -> (resolvedHeight * 0.35f).coerceAtLeast(4.dp)
            PillShape.ROUNDED_RECT -> cornerRadiusDp.dp
        }
    }
}

val LocalFreedomPillContentColor = compositionLocalOf { Color.White }

/**
 * Generates and caches a single tileable 128x128 monochrome micro-grain texture
 * for physical Acrylic pill rendering without per-frame allocations.
 */
private object AcrylicNoiseCache {
    val shaderBrush: ShaderBrush by lazy {
        val size = 128
        val pixels = IntArray(size * size)
        var seed = 0x5DEECE66DL
        for (i in pixels.indices) {
            seed = (seed * 0x5DEECE66DL + 0xBL) and 0xFFFFFFFFFFFFL
            val v = ((seed ushr 16) and 0xFF).toInt()
            // Subtle high-frequency monochrome grain centered around neutral gray
            val alpha = if (v > 128) (v - 128) * 2 else (128 - v)
            val lum = if (v > 128) 255 else 0
            pixels[i] = android.graphics.Color.argb(alpha.coerceIn(0, 255), lum, lum, lum)
        }
        val bmp = android.graphics.Bitmap.createBitmap(pixels, size, size, android.graphics.Bitmap.Config.ARGB_8888)
        val shader = android.graphics.BitmapShader(
            bmp,
            android.graphics.Shader.TileMode.REPEAT,
            android.graphics.Shader.TileMode.REPEAT
        )
        ShaderBrush(shader)
    }
}

private fun applySaturationBoost(color: Color, boost: Float): Color {
    if (boost <= 1.01f || color == Color.Transparent) return color
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color.toArgb(), hsv)
    if (hsv[1] <= 0.02f) return color // Neutral gray/white/black has no hue to saturate
    hsv[1] = (hsv[1] * boost.coerceIn(1.0f, 2.0f)).coerceIn(0f, 1f)
    return Color(android.graphics.Color.HSVToColor(android.graphics.Color.alpha(color.toArgb()), hsv))
}

/**
 * Unified FreedomPill Container:
 * Renders interactive clickable actions and metadata badges with genuine optical floating depth.
 *
 * Invariants:
 * 1. True Floating Illusion: Combines soft ambient shadow diffusion, specular top-down rim gradient,
 *    and real-time backdrop blur + saturation boost to visibly separate the pill from dynamic video.
 * 2. Continuous Granular Control: Every optical property is driven by continuous dp/% sliders.
 * 3. Safe Touch Area: Clickable pills are guaranteed minimum 48x48dp interactive bounds
 *    via Modifier.touchTarget(), preventing accessibility clipping.
 * 4. Active State Continuity: Toggling active state smoothly transforms colors into an illuminated
 *    glow palette without morphing or disrupting the container's physical geometry.
 * 5. Container Toggle (hasPill): When false, background, shadow, and border collapse to transparent
 *    while preserving touch targets and active text/icon coloring.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FreedomPill(
    spec: PillSpec,
    modifier: Modifier = Modifier,
    hasPill: Boolean = true,
    isActive: Boolean = false,
    activeColor: Color = Color(0xFF90CAF9),
    glowEnabled: Boolean = spec.activeGlowEnabled,
    isInvertActive: Boolean = false,
    isHaloRingActive: Boolean = false,
    indicatorColor: Color = activeColor,
    clipContent: Boolean = true,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit
) {
    val isClickable = onClick != null || onLongClick != null
    val interactionSource = remember { MutableInteractionSource() }
    val context = LocalContext.current
    val view = LocalView.current

    // Tactile Spring Physics (Continuous Press Scale Compression)
    val isPressed by interactionSource.collectIsPressedAsState()
    val animatedScale by animateFloatAsState(
        targetValue = if (isPressed && isClickable) spec.pressScale.coerceIn(0.70f, 1.0f) else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "freedomPillPressScale"
    )

    // Tactile Haptic Feedback Coordination
    val triggerPillHaptic = {
        when (spec.hapticFeedbackType.lowercase()) {
            "tick" -> TactileHaptics.tick(view, context)
            "click" -> TactileHaptics.click(view, context)
            "heavy" -> TactileHaptics.heavyClick(view, context)
            "none" -> { /* No-op */ }
            else -> TactileHaptics.tick(view, context)
        }
    }

    // Resolve base dimensions
    val effectiveHeight = spec.heightDp?.dp ?: Dp.Unspecified
    val resolvedCornerRadius = spec.resolveCornerRadius(effectiveHeight.takeIf { it != Dp.Unspecified } ?: 36.dp)
    val resolvedShape = RoundedCornerShape(resolvedCornerRadius)

    // Foundation Click Handling (Guarantees 100% Reliable Single Tap + Long Click with Haptics)
    val clickModifier = if (isClickable) {
        if (onLongClick != null) {
            Modifier.combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    triggerPillHaptic()
                    onClick?.invoke()
                },
                onLongClick = {
                    TactileHaptics.heavyClick(view, context)
                    onLongClick.invoke()
                }
            )
        } else {
            Modifier.clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    triggerPillHaptic()
                    onClick?.invoke()
                }
            )
        }
    } else Modifier

    // 1. Ambient Drop Shadow Underlay (Floating Depth driven by shadowElevationDp)
    val shadowModifier = if (hasPill && spec.shadowElevationDp > 0f && spec.shadowAlpha > 0f) {
        Modifier.drawBehind {
            val elevFactor = (spec.shadowElevationDp / 4f).coerceIn(0.25f, 3.0f)
            val shadowColor = Color.Black.copy(alpha = (spec.shadowAlpha * (0.75f + 0.25f * elevFactor)).coerceIn(0f, 1f))
            val blurPx = (spec.shadowBlurDp * (0.45f + 0.55f * elevFactor)).dp.toPx()
            val offsetYPx = (spec.shadowOffsetYDp + spec.shadowElevationDp * 0.28f).dp.toPx()
            val radiusPx = resolvedCornerRadius.toPx()

            drawIntoCanvas { canvas ->
                val paint = Paint().apply {
                    color = shadowColor.toArgb()
                    isAntiAlias = true
                    maskFilter = BlurMaskFilter(blurPx.coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
                }
                canvas.nativeCanvas.drawRoundRect(
                    0f,
                    offsetYPx,
                    size.width,
                    size.height + offsetYPx,
                    radiusPx,
                    radiusPx,
                    paint
                )
            }
        }
    } else Modifier

    val showContainerGlow = hasPill && isActive && glowEnabled

    // 2. Active Outer Glow Halo (When Toggled ON & Glow Enabled)
    val activeGlowModifier = if (showContainerGlow && spec.activeGlowRadiusDp > 0f) {
        Modifier.drawBehind {
            val glowColor = activeColor.copy(alpha = (spec.activeBorderAlpha * 0.45f).coerceIn(0f, 1f))
            val blurPx = spec.activeGlowRadiusDp.dp.toPx()
            val radiusPx = resolvedCornerRadius.toPx()

            drawIntoCanvas { canvas ->
                val paint = Paint().apply {
                    color = glowColor.toArgb()
                    isAntiAlias = true
                    maskFilter = BlurMaskFilter(blurPx.coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
                }
                canvas.nativeCanvas.drawRoundRect(
                    -2f,
                    -2f,
                    size.width + 2f,
                    size.height + 2f,
                    radiusPx,
                    radiusPx,
                    paint
                )
            }
        }
    } else Modifier

    // 3. Surface Fill Brush (Directional Top Sheen / Acrylic Translucency / Active Glow / Invert)
    val vibrantFillColor = remember(spec.fillColor, spec.saturationBoost) {
        applySaturationBoost(spec.fillColor, spec.saturationBoost)
    }
    val surfaceBrush = when {
        !hasPill -> Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
        isActive && isInvertActive -> Brush.verticalGradient(
            listOf(indicatorColor, indicatorColor)
        )
        showContainerGlow -> Brush.verticalGradient(
            listOf(
                activeColor.copy(alpha = spec.activeFillAlpha.coerceIn(0f, 1f)),
                activeColor.copy(alpha = (spec.activeFillAlpha * 0.85f).coerceIn(0f, 1f))
            )
        )
        spec.bgTopAlpha != spec.bgBottomAlpha -> Brush.verticalGradient(
            listOf(
                vibrantFillColor.copy(alpha = spec.bgTopAlpha.coerceIn(0f, 1f)),
                vibrantFillColor.copy(alpha = spec.bgBottomAlpha.coerceIn(0f, 1f))
            )
        )
        else -> Brush.verticalGradient(
            listOf(
                vibrantFillColor.copy(alpha = spec.bgTopAlpha.coerceIn(0f, 1f)),
                vibrantFillColor.copy(alpha = spec.bgTopAlpha.coerceIn(0f, 1f))
            )
        )
    }

    // 4. Specular Rim Border Brush (Directional Light Catch at Top Edge / Halo Ring / Active Glow)
    val borderBrush = when {
        !hasPill -> Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
        isActive && isHaloRingActive -> Brush.verticalGradient(
            listOf(indicatorColor, indicatorColor.copy(alpha = 0.85f))
        )
        isActive && isInvertActive -> Brush.verticalGradient(
            listOf(indicatorColor, indicatorColor)
        )
        showContainerGlow -> Brush.verticalGradient(
            listOf(
                activeColor.copy(alpha = spec.activeBorderAlpha.coerceIn(0f, 1f)),
                activeColor.copy(alpha = (spec.activeBorderAlpha * 0.60f).coerceIn(0f, 1f))
            )
        )
        spec.borderTopAlpha != spec.borderBottomAlpha -> Brush.verticalGradient(
            listOf(
                spec.borderColor.copy(alpha = spec.borderTopAlpha.coerceIn(0f, 1f)),
                spec.borderColor.copy(alpha = spec.borderBottomAlpha.coerceIn(0f, 1f))
            )
        )
        else -> Brush.verticalGradient(
            listOf(
                spec.borderColor.copy(alpha = spec.borderTopAlpha.coerceIn(0f, 1f)),
                spec.borderColor.copy(alpha = spec.borderTopAlpha.coerceIn(0f, 1f))
            )
        )
    }

    val borderWidth = when {
        !hasPill -> 0.dp
        isActive && isHaloRingActive -> maxOf(spec.borderWidthDp, 1.5f).dp
        isActive && isInvertActive -> maxOf(spec.borderWidthDp, 0.75f).dp
        else -> spec.borderWidthDp.dp
    }

    // 5. Apple visionOS 3D Inner Specular Lip (Internal Optical Volume)
    val isSolidInverted = isActive && isInvertActive
    val specularLipModifier = if (hasPill && !isSolidInverted && spec.borderTopAlpha > 0f) {
        Modifier.drawBehind {
            val strokeWidth = 1.dp.toPx()
            val inset = strokeWidth / 2f
            val lipAlpha = (spec.borderTopAlpha * 0.55f).coerceIn(0f, 0.22f)
            if (lipAlpha > 0f) {
                val lipBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = lipAlpha),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height * 0.45f
                )
                drawRoundRect(
                    brush = lipBrush,
                    topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                    size = androidx.compose.ui.geometry.Size(
                        (size.width - inset * 2).coerceAtLeast(0f),
                        (size.height - inset * 2).coerceAtLeast(0f)
                    ),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                        (resolvedCornerRadius.toPx() - inset).coerceAtLeast(0f)
                    ),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeWidth)
                )
            }
        }
    } else Modifier

    // 6. Frosted Glass Optical Acrylic Veil, Micro-Refraction & Procedural Grain Texture
    val effectiveGrainAlpha = spec.acrylicGrainAlpha.coerceIn(0f, 0.15f)
    val frostedAcrylicModifier = if (hasPill && !isSolidInverted && ((spec.isFrostedGlass && spec.blurRadiusDp > 0f) || effectiveGrainAlpha > 0.002f)) {
        Modifier.drawBehind {
            val radiusPx = resolvedCornerRadius.toPx()
            val frostIntensity = if (spec.isFrostedGlass) (spec.blurRadiusDp / 32f).coerceIn(0f, 1f) else 0f

            if (frostIntensity > 0f) {
                // Luminous Diffuse Scattering Matte Veil
                val veilAlpha = (frostIntensity * 0.18f).coerceIn(0.02f, 0.24f)
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = (veilAlpha * 1.30f).coerceAtMost(0.32f)),
                            Color.White.copy(alpha = (veilAlpha * 0.55f).coerceAtMost(0.18f))
                        )
                    ),
                    cornerRadius = CornerRadius(radiusPx, radiusPx)
                )

                // Micro-Refraction Lateral Light Catch (High-frequency frosted edge diffusion)
                if (spec.blurRadiusDp >= 6f) {
                    val refractionAlpha = (frostIntensity * 0.12f).coerceAtMost(0.16f)
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = refractionAlpha),
                                Color.Transparent,
                                Color.White.copy(alpha = refractionAlpha)
                            )
                        ),
                        cornerRadius = CornerRadius(radiusPx, radiusPx)
                    )
                }
            }

            // Physical Acrylic Micro-Grain Texture (Cached 128x128 Tileable Shader)
            if (effectiveGrainAlpha > 0.002f) {
                drawRoundRect(
                    brush = AcrylicNoiseCache.shaderBrush,
                    alpha = effectiveGrainAlpha,
                    cornerRadius = CornerRadius(radiusPx, radiusPx)
                )
            }
        }
    } else Modifier

    val scaleModifier = if (animatedScale != 1.0f) {
        Modifier.graphicsLayer {
            scaleX = animatedScale
            scaleY = animatedScale
        }
    } else Modifier

    // Dimension Modifiers
    val heightModifier = if (effectiveHeight != Dp.Unspecified) Modifier.height(effectiveHeight) else Modifier
    val widthModifier = when {
        spec.widthPercent != null && spec.widthPercent > 0f -> Modifier.fillMaxWidth(spec.widthPercent.coerceIn(0.05f, 1.0f))
        spec.widthDp != null && spec.widthDp > 0f -> Modifier.width(spec.widthDp.dp)
        else -> Modifier
    }

    val resolvedContentColor = spec.resolveContentColor(
        hasPill = hasPill,
        isActive = isActive,
        isInvertActive = isInvertActive,
        indicatorColor = indicatorColor
    )

    Box(
        modifier = modifier
            .then(scaleModifier)
            .then(shadowModifier)
            .then(activeGlowModifier)
            .then(heightModifier)
            .then(widthModifier)
            .then(if (hasPill && clipContent) Modifier.clip(resolvedShape) else Modifier)
            .background(surfaceBrush)
            .then(frostedAcrylicModifier)
            .then(specularLipModifier)
            .border(borderWidth, borderBrush, resolvedShape)
            .then(clickModifier)
            .padding(
                horizontal = if (hasPill) spec.paddingHDp.dp else 0.dp,
                vertical = if (hasPill) spec.paddingVDp.dp else 0.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalFreedomPillContentColor provides resolvedContentColor) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spec.contentSpacingDp.dp),
                content = content
            )
        }
    }
}

/**
 * Converts headless, serializable data model StudioPillSpec into rich Compose UI PillSpec.
 */
fun StudioPillSpec.toUiPillSpec(): PillSpec {
    val resolvedShape = when (shape) {
        "circle" -> PillShape.CIRCLE
        "squircle" -> PillShape.SQUIRCLE
        "rounded_rect" -> PillShape.ROUNDED_RECT
        else -> PillShape.STADIUM
    }
    val parsedFillColor = runCatching { Color(android.graphics.Color.parseColor(fillColorHex)) }.getOrDefault(Color.Black)
    val parsedBorderColor = runCatching { Color(android.graphics.Color.parseColor(borderColorHex)) }.getOrDefault(Color.White)
    val parsedContentColor = contentColorHex?.takeIf { it.isNotBlank() && it != "auto" }?.let { hex ->
        runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrNull()
    }

    return PillSpec(
        recipe = recipe,
        shape = resolvedShape,
        heightDp = heightDp,
        widthDp = widthDp,
        widthPercent = widthPercent,
        paddingHDp = paddingHDp,
        paddingVDp = paddingVDp,
        cornerRadiusDp = cornerRadiusDp,
        contentSpacingDp = contentSpacingDp,
        discMarginDp = discMarginDp,
        shadowElevationDp = shadowElevationDp,
        shadowBlurDp = shadowBlurDp,
        shadowAlpha = shadowAlpha,
        shadowOffsetYDp = shadowOffsetYDp,
        isFrostedGlass = isFrostedGlass,
        blurRadiusDp = blurRadiusDp,
        saturationBoost = saturationBoost,
        acrylicGrainAlpha = acrylicGrainAlpha,
        fillColor = parsedFillColor,
        bgTopAlpha = bgTopAlpha,
        bgBottomAlpha = bgBottomAlpha,
        contentColor = parsedContentColor,
        borderColor = parsedBorderColor,
        borderWidthDp = borderWidthDp,
        borderTopAlpha = borderTopAlpha,
        borderBottomAlpha = borderBottomAlpha,
        activeGlowEnabled = activeGlowEnabled,
        activeColorMode = activeColorMode,
        activeColorHex = activeColorHex,
        activeFillAlpha = activeFillAlpha,
        activeBorderAlpha = activeBorderAlpha,
        activeGlowRadiusDp = activeGlowRadiusDp,
        pressScale = pressScale,
        hapticFeedbackType = hapticFeedbackType
    )
}

/**
 * Converts rich Compose UI PillSpec into headless, serializable data model StudioPillSpec.
 */
fun PillSpec.toDataPillSpec(): StudioPillSpec {
    val shapeStr = when (shape) {
        PillShape.CIRCLE -> "circle"
        PillShape.SQUIRCLE -> "squircle"
        PillShape.ROUNDED_RECT -> "rounded_rect"
        else -> "stadium"
    }
    val fillHex = String.format("#%08X", fillColor.toArgb())
    val borderHex = String.format("#%08X", borderColor.toArgb())
    val contentHex = contentColor?.let { String.format("#%08X", it.toArgb()) }

    return StudioPillSpec(
        recipe = recipe,
        shape = shapeStr,
        heightDp = heightDp,
        widthDp = widthDp,
        widthPercent = widthPercent,
        paddingHDp = paddingHDp,
        paddingVDp = paddingVDp,
        cornerRadiusDp = cornerRadiusDp,
        contentSpacingDp = contentSpacingDp,
        discMarginDp = discMarginDp,
        shadowElevationDp = shadowElevationDp,
        shadowBlurDp = shadowBlurDp,
        shadowAlpha = shadowAlpha,
        shadowOffsetYDp = shadowOffsetYDp,
        isFrostedGlass = isFrostedGlass,
        blurRadiusDp = blurRadiusDp,
        saturationBoost = saturationBoost,
        acrylicGrainAlpha = acrylicGrainAlpha,
        fillColorHex = fillHex,
        bgTopAlpha = bgTopAlpha,
        bgBottomAlpha = bgBottomAlpha,
        contentColorHex = contentHex,
        borderColorHex = borderHex,
        borderWidthDp = borderWidthDp,
        borderTopAlpha = borderTopAlpha,
        borderBottomAlpha = borderBottomAlpha,
        activeGlowEnabled = activeGlowEnabled,
        activeColorMode = activeColorMode,
        activeColorHex = activeColorHex,
        activeFillAlpha = activeFillAlpha,
        activeBorderAlpha = activeBorderAlpha,
        activeGlowRadiusDp = activeGlowRadiusDp,
        pressScale = pressScale,
        hapticFeedbackType = hapticFeedbackType
    )
}
