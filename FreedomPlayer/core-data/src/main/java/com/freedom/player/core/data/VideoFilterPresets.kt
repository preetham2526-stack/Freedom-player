package com.freedom.player.core.data

/**
 * Single source of truth for video color grading, tone mapping, and visual filter presets.
 * Powered by zero-copy real-time native libmpv shader properties:
 * - contrast (-100 to 100)
 * - brightness (-100 to 100)
 * - gamma (-100 to 100)
 * - saturation (-100 to 100)
 * - hue (-100 to 100)
 */
data class VideoFilterProfile(
    val id: String,
    val name: String,
    val description: String,
    val contrast: Int = 0,
    val brightness: Int = 0,
    val gamma: Int = 0,
    val saturation: Int = 0,
    val hue: Int = 0
)

object VideoFilterPresets {
    const val PRESET_OFF = "off"
    const val PRESET_VIVID = "vivid"
    const val PRESET_CINEMATIC = "cinematic"
    const val PRESET_DRAMATIC = "dramatic"
    const val PRESET_GHIBLI = "ghibli"
    const val PRESET_NEON_POP = "neon_pop"
    const val PRESET_DEEP_BLACK = "deep_black"
    const val PRESET_ANIME = "anime"
    const val PRESET_EYE_CARE = "eye_care"
    const val PRESET_CUSTOM = "custom"

    val ALL_PRESETS: List<VideoFilterProfile> = listOf(
        VideoFilterProfile(
            id = PRESET_OFF,
            name = "Original",
            description = "Raw unaltered video source (Zero color grading)",
            contrast = 0,
            brightness = 0,
            gamma = 0,
            saturation = 0,
            hue = 0
        ),
        VideoFilterProfile(
            id = PRESET_VIVID,
            name = "Vivid",
            description = "Punchy contrast, deeper blacks, vibrant saturated colors",
            contrast = 10,
            brightness = 1,
            gamma = -4,
            saturation = 22,
            hue = 0
        ),
        VideoFilterProfile(
            id = PRESET_CINEMATIC,
            name = "Cinematic",
            description = "35mm motion picture aesthetic, warm contrast, rich dark tones",
            contrast = 5,
            brightness = -2,
            gamma = 3,
            saturation = -6,
            hue = 2
        ),
        VideoFilterProfile(
            id = PRESET_DRAMATIC,
            name = "Dramatic",
            description = "Intense shadows, high dynamic punch, deep contrast",
            contrast = 15,
            brightness = -4,
            gamma = 0,
            saturation = 14,
            hue = 0
        ),
        VideoFilterProfile(
            id = PRESET_GHIBLI,
            name = "Ghibli Style",
            description = "Nostalgic golden-hour warmth, soft gamma, lush greens & blues",
            contrast = 6,
            brightness = 2,
            gamma = 5,
            saturation = 18,
            hue = 4
        ),
        VideoFilterProfile(
            id = PRESET_NEON_POP,
            name = "Neon Pop",
            description = "Hyper-saturated modern look, vibrant highlights, electric tones",
            contrast = 12,
            brightness = 3,
            gamma = -2,
            saturation = 35,
            hue = 0
        ),
        VideoFilterProfile(
            id = PRESET_DEEP_BLACK,
            name = "Deep Black",
            description = "OLED true-black contrast with deep shadow roll-off",
            contrast = 18,
            brightness = -6,
            gamma = -3,
            saturation = 8,
            hue = 0
        ),
        VideoFilterProfile(
            id = PRESET_ANIME,
            name = "Anime / Clean",
            description = "Crisp midtones, balanced vibrance, and clean edge clarity",
            contrast = 8,
            brightness = 2,
            gamma = -2,
            saturation = 18,
            hue = 0
        ),
        VideoFilterProfile(
            id = PRESET_EYE_CARE,
            name = "Eye Care / Night",
            description = "Softened highlights, warm tint, elevated shadow detail",
            contrast = -4,
            brightness = -6,
            gamma = 8,
            saturation = -15,
            hue = 6
        ),
        VideoFilterProfile(
            id = PRESET_CUSTOM,
            name = "Custom",
            description = "User fine-tuned visual parameters",
            contrast = 0,
            brightness = 0,
            gamma = 0,
            saturation = 0,
            hue = 0
        )
    )

    fun getProfile(id: String): VideoFilterProfile =
        ALL_PRESETS.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: ALL_PRESETS[0]
}
