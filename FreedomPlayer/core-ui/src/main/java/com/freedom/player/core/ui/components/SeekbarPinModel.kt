package com.freedom.player.core.ui.components

import androidx.compose.ui.graphics.Color
import kotlin.math.roundToInt

/**
 * Shared constants, validation, and resolution helpers for Landscape circular seekbar pin customization.
 * Portrait [PortraitCapsuleScrubber] and non-circular Landscape styles (mx, mpv, m3_wavy, ruler)
 * are intentionally decoupled from these overrides.
 */
object SeekbarPinDefaults {
    const val PIN_STYLE_AUTO = "auto"
    const val PIN_STYLE_SOLID = "solid"
    const val PIN_STYLE_BORDERED = "bordered"
    const val PIN_STYLE_RING = "ring"
    const val PIN_STYLE_HALO = "halo"

    const val PIN_SIZE_AUTO = "auto"
    const val PIN_EXCITED_SIZE_AUTO = "auto"

    const val PIN_COLOR_AUTO = "auto"
    const val PIN_COLOR_TRACK = "track"
    const val PIN_COLOR_WHITE = "white"
    const val PIN_COLOR_ACCENT = "accent"

    const val MIN_REST_RADIUS_DP = 0f
    const val MAX_REST_RADIUS_DP = 14f
    const val MIN_EXCITED_RADIUS_DP = 4f
    const val MAX_EXCITED_RADIUS_DP = 20f

    val CIRCULAR_PIN_STYLES: Set<String> = setOf(
        "youtube",
        "mpv-android",
        "mpv_android",
        "capsule",
        "capsule_groove",
        "infuse",
        "flow",
        "minimal",
        "gradient"
    )

    val CAPSULE_HOUSING_PRESETS: List<Pair<String, String>> = listOf(
        "frosted_dark" to "iOS Frosted Dark",
        "glass_light" to "Frosted White Acrylic",
        "brushed_metal" to "Infuse Onyx Acrylic",
        "liquid_glass" to "Liquid Glass",
        "obsidian" to "OLED Black",
        "none" to "Groove Only"
    )
}

/**
 * Returns true when [seekbarStyle] belongs to the 7 circular-dot Landscape styles
 * that support circular pin customization.
 */
fun isCircularPinSeekbarStyle(seekbarStyle: String): Boolean {
    val normalized = seekbarStyle.trim().lowercase()
    if (normalized.isEmpty()) return true // default is "youtube"
    return normalized in SeekbarPinDefaults.CIRCULAR_PIN_STYLES
}

fun normalizeSeekbarPinStyle(pinStyle: String): String {
    return when (pinStyle.trim().lowercase()) {
        SeekbarPinDefaults.PIN_STYLE_SOLID -> SeekbarPinDefaults.PIN_STYLE_SOLID
        SeekbarPinDefaults.PIN_STYLE_BORDERED -> SeekbarPinDefaults.PIN_STYLE_BORDERED
        SeekbarPinDefaults.PIN_STYLE_RING -> SeekbarPinDefaults.PIN_STYLE_RING
        SeekbarPinDefaults.PIN_STYLE_HALO -> SeekbarPinDefaults.PIN_STYLE_HALO
        else -> SeekbarPinDefaults.PIN_STYLE_AUTO
    }
}

fun seekbarPinStyleDisplayName(pinStyle: String): String {
    return when (normalizeSeekbarPinStyle(pinStyle)) {
        SeekbarPinDefaults.PIN_STYLE_SOLID -> "Solid Dot"
        SeekbarPinDefaults.PIN_STYLE_BORDERED -> "Bordered Dot"
        SeekbarPinDefaults.PIN_STYLE_RING -> "Hollow Ring"
        SeekbarPinDefaults.PIN_STYLE_HALO -> "Glowing Halo"
        else -> "Auto"
    }
}

fun parseSeekbarPinRadiusDp(sizeMode: String, minDp: Float, maxDp: Float): Float? {
    val trimmed = sizeMode.trim()
    if (trimmed.isEmpty() || trimmed.equals("auto", ignoreCase = true)) return null
    return trimmed.removePrefix("custom_").toFloatOrNull()?.coerceIn(minDp, maxDp)
}

fun formatSeekbarPinRadiusValue(dp: Float): String {
    val rounded = (dp * 10f).roundToInt() / 10f
    return rounded.toString()
}

fun formatSeekbarPinRadiusLabel(sizeMode: String, minDp: Float, maxDp: Float): String {
    val parsed = parseSeekbarPinRadiusDp(sizeMode, minDp, maxDp) ?: return "Auto"
    val rounded = (parsed * 10f).roundToInt() / 10f
    return if (rounded == 0f) "0 dp (Hidden)" else "$rounded dp"
}

fun parseHexColorOrNull(hex: String): Color? {
    val cleaned = hex.trim().removePrefix("#")
    if (cleaned.length != 6 && cleaned.length != 8) return null
    val argb = cleaned.toLongOrNull(16) ?: return null
    return if (cleaned.length == 6) {
        Color((0xFF000000L or argb).toInt())
    } else {
        Color(argb.toInt())
    }
}

fun resolveSeekbarPinColor(
    pinColorMode: String,
    styleDefaultColor: Color,
    trackActiveColor: Color,
    themeAccentColor: Color
): Color {
    val trimmed = pinColorMode.trim()
    if (trimmed.startsWith("#")) {
        parseHexColorOrNull(trimmed)?.let { return it }
    }
    return when (trimmed.lowercase()) {
        SeekbarPinDefaults.PIN_COLOR_TRACK -> trackActiveColor
        SeekbarPinDefaults.PIN_COLOR_WHITE -> Color.White
        SeekbarPinDefaults.PIN_COLOR_ACCENT -> themeAccentColor
        else -> styleDefaultColor
    }
}

fun seekbarPinColorDisplayName(pinColorMode: String): String {
    val trimmed = pinColorMode.trim()
    if (trimmed.startsWith("#")) return trimmed.uppercase()
    return when (trimmed.lowercase()) {
        SeekbarPinDefaults.PIN_COLOR_TRACK -> "Track"
        SeekbarPinDefaults.PIN_COLOR_WHITE -> "White"
        SeekbarPinDefaults.PIN_COLOR_ACCENT -> "Accent"
        else -> "Auto"
    }
}

fun formatSeekbarPinSummary(
    pinStyle: String,
    pinSize: String,
    pinExcitedSize: String,
    pinColor: String
): String {
    val normStyle = normalizeSeekbarPinStyle(pinStyle)
    val restDp = parseSeekbarPinRadiusDp(pinSize, SeekbarPinDefaults.MIN_REST_RADIUS_DP, SeekbarPinDefaults.MAX_REST_RADIUS_DP)
    val excitedDp = parseSeekbarPinRadiusDp(pinExcitedSize, SeekbarPinDefaults.MIN_EXCITED_RADIUS_DP, SeekbarPinDefaults.MAX_EXCITED_RADIUS_DP)
    val normColor = pinColor.trim().ifBlank { SeekbarPinDefaults.PIN_COLOR_AUTO }

    val allAuto = normStyle == SeekbarPinDefaults.PIN_STYLE_AUTO &&
        restDp == null &&
        excitedDp == null &&
        normColor.equals(SeekbarPinDefaults.PIN_COLOR_AUTO, ignoreCase = true)
    if (allAuto) return "Auto (Match Seekbar)"

    val parts = buildList {
        if (normStyle != SeekbarPinDefaults.PIN_STYLE_AUTO) add(seekbarPinStyleDisplayName(normStyle))
        if (restDp != null || excitedDp != null) {
            val restStr = restDp?.let { "${((it * 10f).roundToInt() / 10f)}dp" } ?: "Auto"
            val excStr = excitedDp?.let { "${((it * 10f).roundToInt() / 10f)}dp" } ?: "Auto"
            add("$restStr → $excStr")
        }
        if (!normColor.equals(SeekbarPinDefaults.PIN_COLOR_AUTO, ignoreCase = true)) {
            add(seekbarPinColorDisplayName(normColor))
        }
    }
    return parts.joinToString(" • ")
}
