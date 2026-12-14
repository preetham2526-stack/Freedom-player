package com.freedom.player.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

fun contrastTextOn(background: Color): Color {
    return if (background.luminance() > 0.55f) Color(0xFF0B0E14) else Color.White
}

// #121212 matches filemanager.html's --bg-base exactly. The design has no light-mode
// variant at all — every mockup file is fixed-dark — so this is not conditional on the
// system's light/dark setting (isSystemInDarkTheme() would silently render a white theme
// on any OS/device without a system dark mode to read from, e.g. Android 9 and earlier).
//
// Two distinct accents, not one — confirmed against the actual mockup sources, not a
// stylistic choice: filemanager.html's own theme picker (THEMES.dark) uses #88A9C3 as its
// real default accent everywhere in the browser; mockup.html/portrait.html (the player
// screens) hardcode #4FC3F7 (sky blue) with no theme system of their own. The FAB's sky
// blue is a further special case on top of that — filemanager.html's `.fab` is neutral
// bg-card (#333) by default and only becomes `.fab.has-played` (#4FC3F7) when there's
// actually a last-played video to resume — so it reuses playerAccent's value rather than
// the browser's own accent.
val LocalFreedomColors = staticCompositionLocalOf {
    getFreedomColors("dark")
}

data class FreedomColors(
    val background: Color,
    val text: Color,
    val accent: Color,
    val playerAccent: Color = Color(0xFF4FC3F7),
    val surface: Color = Color(0xFF161B26),
    val folderColor: Color = Color(0xFF4F7A9F),
    val badgeColor: Color = accent,
    val volumeColor: Color = FreedomPalette.VolumeBlue,
    val brightnessColor: Color = FreedomPalette.BrightnessYellow,
    val textSecondary: Color = Color(0xFF8B949E),
    val badgeRed: Color = Color(0xFFC84048),
    val searchBarBackground: Color = surface,
    val navBarColor: Color = background,
    val surfaceContainerLow: Color = Color(0xFF10141D),
    val surfaceContainer: Color = Color(0xFF161B26),
    val surfaceContainerHigh: Color = Color(0xFF1D2331),
    val chromeSurface: Color = Color(0xFF1B2B3D),
    val outlineVariant: Color = Color(0x14FFFFFF),
    val onSurfaceVariant: Color = textSecondary
)

/** Resolves semantic palette tokens for each of the app's selectable themes. */
fun getFreedomColors(
    themeKey: String,
    customAccentHex: String = "",
    customFolderColorHex: String = "",
    customVolumeColorHex: String = "",
    customBrightnessColorHex: String = "",
    customBadgeColorHex: String = ""
): FreedomColors {
    val base = when (themeKey.lowercase()) {
        "fossify", "fossify_slate" -> FreedomColors(
            background = Color(0xFF121417),
            surface = Color(0xFF1A1D21),
            surfaceContainerLow = Color(0xFF15181C),
            surfaceContainer = Color(0xFF1E2227),
            surfaceContainerHigh = Color(0xFF1F2730),
            chromeSurface = Color(0xFF1E2E3A),
            searchBarBackground = Color(0xFF1E2E3A),
            navBarColor = Color(0xFF1E2E3A),
            folderColor = Color(0xFF3498DB),
            text = Color(0xFFEDF2F7),
            textSecondary = Color(0xFF94A3B8),
            accent = Color(0xFF38A3E0),
            playerAccent = Color(0xFF4FC3F7),
            outlineVariant = Color(0x16FFFFFF),
            onSurfaceVariant = Color(0xFF94A3B8)
        )
        "plum", "editorial_plum" -> FreedomColors(
            background = Color(0xFF141218),
            surface = Color(0xFF211F26),
            surfaceContainerLow = Color(0xFF1A1820),
            surfaceContainer = Color(0xFF211F26),
            surfaceContainerHigh = Color(0xFF2B2930),
            searchBarBackground = Color(0xFF211F26),
            navBarColor = Color(0xFF141218),
            folderColor = Color(0xFF9A82DB),
            text = Color(0xFFE6E0E9),
            textSecondary = Color(0xFFCAC4D0),
            accent = Color(0xFFD0BCFF),
            playerAccent = Color(0xFF4FC3F7),
            outlineVariant = Color(0x18FFFFFF),
            onSurfaceVariant = Color(0xFFCAC4D0)
        )
        "sapphire", "midnight_sapphire" -> FreedomColors(
            background = Color(0xFF070B14),
            surface = Color(0xFF111827),
            surfaceContainerLow = Color(0xFF0B101C),
            surfaceContainer = Color(0xFF111827),
            surfaceContainerHigh = Color(0xFF1A2438),
            searchBarBackground = Color(0xFF111827),
            navBarColor = Color(0xFF070B14),
            folderColor = Color(0xFF38BDF8),
            text = Color(0xFFF0F6FF),
            textSecondary = Color(0xFF94A3B8),
            accent = Color(0xFF38BDF8),
            playerAccent = Color(0xFF38BDF8),
            outlineVariant = Color(0x18FFFFFF),
            onSurfaceVariant = Color(0xFF94A3B8)
        )
        "emerald", "emerald_forest" -> FreedomColors(
            background = Color(0xFF09120E),
            surface = Color(0xFF111F19),
            surfaceContainerLow = Color(0xFF0D1813),
            surfaceContainer = Color(0xFF111F19),
            surfaceContainerHigh = Color(0xFF1A2D25),
            searchBarBackground = Color(0xFF111F19),
            navBarColor = Color(0xFF09120E),
            folderColor = Color(0xFF34D399),
            text = Color(0xFFECFDF5),
            textSecondary = Color(0xFF9CA3AF),
            accent = Color(0xFF34D399),
            playerAccent = Color(0xFF34D399),
            outlineVariant = Color(0x18FFFFFF),
            onSurfaceVariant = Color(0xFF9CA3AF)
        )
        "crimson", "crimson_velvet" -> FreedomColors(
            background = Color(0xFF140B0E),
            surface = Color(0xFF211217),
            surfaceContainerLow = Color(0xFF1A0E12),
            surfaceContainer = Color(0xFF211217),
            surfaceContainerHigh = Color(0xFF2D1920),
            searchBarBackground = Color(0xFF211217),
            navBarColor = Color(0xFF140B0E),
            folderColor = Color(0xFFFB7185),
            text = Color(0xFFFFF1F2),
            textSecondary = Color(0xFFC4A6AC),
            accent = Color(0xFFFB7185),
            playerAccent = Color(0xFF4FC3F7),
            outlineVariant = Color(0x18FFFFFF),
            onSurfaceVariant = Color(0xFFC4A6AC)
        )
        "oled" -> FreedomColors(
            background = Color(0xFF000000),
            surface = Color(0xFF0C0D10),
            surfaceContainerLow = Color(0xFF060708),
            surfaceContainer = Color(0xFF121418),
            surfaceContainerHigh = Color(0xFF1A1C22),
            searchBarBackground = Color(0xFF0C0D10),
            navBarColor = Color(0xFF000000),
            folderColor = Color(0xFF3897F0),
            text = Color(0xFFFFFFFF),
            textSecondary = Color(0xFF8E8E93),
            accent = Color(0xFF0A84FF),
            playerAccent = Color(0xFF4FC3F7),
            outlineVariant = Color(0x1FFFFFFF),
            onSurfaceVariant = Color(0xFF8E8E93)
        )
        "charcoal", "deus", "jellybeans" -> FreedomColors(
            background = Color(0xFF141416),
            surface = Color(0xFF1D1E22),
            surfaceContainerLow = Color(0xFF17181B),
            surfaceContainer = Color(0xFF222328),
            surfaceContainerHigh = Color(0xFF2A2B31),
            searchBarBackground = Color(0xFF1D1E22),
            navBarColor = Color(0xFF141416),
            folderColor = Color(0xFF88A9C3),
            text = Color(0xFFF3F4F6),
            textSecondary = Color(0xFF9CA3AF),
            accent = Color(0xFF60A5FA),
            playerAccent = Color(0xFF4FC3F7),
            outlineVariant = Color(0x18FFFFFF),
            onSurfaceVariant = Color(0xFF9CA3AF)
        )
        "monochrome", "studio_monochrome" -> FreedomColors(
            background = Color(0xFF090A0C),
            surface = Color(0xFF121418),
            surfaceContainerLow = Color(0xFF0E1014),
            surfaceContainer = Color(0xFF13151A),
            surfaceContainerHigh = Color(0xFF1A1D24),
            searchBarBackground = Color(0xFF121418),
            navBarColor = Color(0xFF0B0C0F),
            folderColor = Color(0xFF9CA3AF),
            text = Color(0xFFF3F4F6),
            textSecondary = Color(0xFF7D8593),
            accent = Color(0xFFF3F4F6),
            playerAccent = Color(0xFFF3F4F6),
            outlineVariant = Color(0x14FFFFFF),
            onSurfaceVariant = Color(0xFF7D8593)
        )
        "warm", "sepia", "gruvbox", "solarized", "gotham" -> FreedomColors(
            background = Color(0xFF141210),
            surface = Color(0xFF1D1916),
            surfaceContainerLow = Color(0xFF181512),
            surfaceContainer = Color(0xFF231F1B),
            surfaceContainerHigh = Color(0xFF2C2722),
            searchBarBackground = Color(0xFF1D1916),
            navBarColor = Color(0xFF141210),
            folderColor = Color(0xFFD4A373),
            text = Color(0xFFF7F4EE),
            textSecondary = Color(0xFFA89F91),
            accent = Color(0xFFE5A93C),
            playerAccent = Color(0xFF4FC3F7),
            outlineVariant = Color(0x18FFFFFF),
            onSurfaceVariant = Color(0xFFA89F91)
        )
        "light" -> FreedomColors(
            background = Color(0xFFF8F9FA),
            surface = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF1F3F5),
            surfaceContainer = Color(0xFFE9ECEF),
            surfaceContainerHigh = Color(0xFFFFFFFF),
            searchBarBackground = Color(0xFFFFFFFF),
            navBarColor = Color(0xFFEEF0F2),
            folderColor = Color(0xFF1976D2),
            text = Color(0xFF0F172A),
            textSecondary = Color(0xFF64748B),
            accent = Color(0xFF0A84FF),
            playerAccent = Color(0xFF0288D1),
            outlineVariant = Color(0x14000000),
            onSurfaceVariant = Color(0xFF64748B)
        )
        else -> FreedomColors( // "dark" / "cinema" / "slate" Cinema Dark Default
            background = Color(0xFF0B0E14),
            surface = Color(0xFF161B26),
            surfaceContainerLow = Color(0xFF10141D),
            surfaceContainer = Color(0xFF161B26),
            surfaceContainerHigh = Color(0xFF1D2331),
            searchBarBackground = Color(0xFF161B26),
            navBarColor = Color(0xFF0B0E14),
            folderColor = Color(0xFF4F7A9F),
            text = Color(0xFFE6EDF3),
            textSecondary = Color(0xFF8B949E),
            accent = Color(0xFF0A84FF),
            playerAccent = Color(0xFF4FC3F7),
            outlineVariant = Color(0x14FFFFFF),
            onSurfaceVariant = Color(0xFF8B949E)
        )
    }
    var result = if (customAccentHex.isNotBlank()) {
        val parsedAccent = runCatching {
            Color(android.graphics.Color.parseColor(customAccentHex))
        }.getOrNull()
        if (parsedAccent != null) {
            // Accent applies to interactive controls; playerAccent remains isolated cinema tone
            base.copy(accent = parsedAccent, badgeColor = parsedAccent)
        } else {
            base
        }
    } else {
        base
    }

    if (customBadgeColorHex.isNotBlank()) {
        val parsedBadge = runCatching {
            Color(android.graphics.Color.parseColor(customBadgeColorHex))
        }.getOrNull()
        if (parsedBadge != null) {
            result = result.copy(badgeColor = parsedBadge)
        }
    }

    if (customFolderColorHex.isNotBlank()) {
        val parsedFolder = runCatching {
            Color(android.graphics.Color.parseColor(customFolderColorHex))
        }.getOrNull()
        if (parsedFolder != null) {
            result = result.copy(folderColor = parsedFolder)
        }
    }

    if (customVolumeColorHex.isNotBlank()) {
        val parsedVol = runCatching {
            Color(android.graphics.Color.parseColor(customVolumeColorHex))
        }.getOrNull()
        if (parsedVol != null) {
            result = result.copy(volumeColor = parsedVol)
        }
    }

    if (customBrightnessColorHex.isNotBlank()) {
        val parsedBri = runCatching {
            Color(android.graphics.Color.parseColor(customBrightnessColorHex))
        }.getOrNull()
        if (parsedBri != null) {
            result = result.copy(brightnessColor = parsedBri)
        }
    }

    val isFossifyDefault = themeKey.lowercase() in listOf("fossify", "fossify_slate") && customAccentHex.isBlank()
    val resolvedChrome = if (isFossifyDefault) {
        result.chromeSurface
    } else {
        lerp(result.surfaceContainerHigh, result.accent, 0.09f)
    }
    return result.copy(chromeSurface = resolvedChrome)
}

/** Colors reused across several files, pulled from the mockups so there's exactly one
 *  place per value instead of the same hex retyped (and occasionally mistyped) everywhere. */
object FreedomPalette {
    val DialogSurface = Color(0xFF1E1E1E) // filemanager.html --bg-surface
    val DangerRed = Color(0xFFC84048)     // Mellowed out sophisticated crimson
    val CardNeutral = Color(0xFF333333)   // filemanager.html --bg-card: the FAB's default
                                           // (no last-played video) background — only
                                           // becomes playerAccent when .fab.has-played applies
    val StarGold = Color(0xFFFFD700)
    val SuccessGreen = Color(0xFF4CAF50)
    val VolumeBlue = Color(0xFF2196F3)    // mockup.html/portrait.html .slider-fill.vol / .v-slider-fill.vol
    val BrightnessYellow = Color(0xFFFFEB3B) // mockup.html/portrait.html .slider-fill / .v-slider-fill.bri

    fun resolveProgressBarColor(colorKey: String, defaultColor: Color): Color {
        if (colorKey.startsWith("#")) {
            val parsed = runCatching { Color(android.graphics.Color.parseColor(colorKey)) }.getOrNull()
            if (parsed != null) return parsed
        }
        return when (colorKey.lowercase()) {
            "youtube_red", "red" -> Color(0xFFFF0000)
            "white" -> Color.White
            "cyan" -> Color(0xFF00E5FF)
            "green" -> Color(0xFF00E676)
            "orange" -> Color(0xFFFF9100)
            "purple" -> Color(0xFFD500F9)
            "yellow" -> Color(0xFFFFD600)
            "pink" -> Color(0xFFFF4081)
            else -> defaultColor
        }
    }
}

@Composable
fun FreedomTheme(
    themeKey: String = "dark",
    customAccentHex: String = "",
    customFolderColorHex: String = "",
    customVolumeColorHex: String = "",
    customBrightnessColorHex: String = "",
    customBadgeHex: String = "",
    content: @Composable () -> Unit
) {
    val colors = remember(themeKey, customAccentHex, customFolderColorHex, customVolumeColorHex, customBrightnessColorHex, customBadgeHex) {
        getFreedomColors(themeKey, customAccentHex, customFolderColorHex, customVolumeColorHex, customBrightnessColorHex, customBadgeHex)
    }
    CompositionLocalProvider(
        LocalFreedomColors provides colors,
        content = content
    )
}
