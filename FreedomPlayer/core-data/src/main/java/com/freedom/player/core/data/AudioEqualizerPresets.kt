package com.freedom.player.core.data

/**
 * Single source of truth for audio equalizer frequencies, labels, presets, and decibel curves.
 */
object AudioEqualizerPresets {
    val FREQUENCIES_HZ: List<Int> = listOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)

    val FREQUENCY_LABELS: List<String> = listOf(
        "31Hz", "62Hz", "125Hz", "250Hz", "500Hz",
        "1kHz", "2kHz", "4kHz", "8kHz", "16kHz"
    )

    const val PRESET_FLAT = "Flat"
    const val PRESET_BASS_BOOST = "Bass Boost"
    const val PRESET_VOCAL = "Vocal"
    const val PRESET_TREBLE = "Treble"
    const val PRESET_ROCK = "Rock"
    const val PRESET_CLASSICAL = "Classical"
    const val PRESET_CUSTOM = "Custom"

    val STANDARD_PRESETS: List<String> = listOf(
        PRESET_FLAT,
        PRESET_BASS_BOOST,
        PRESET_VOCAL,
        PRESET_TREBLE,
        PRESET_ROCK,
        PRESET_CLASSICAL
    )

    val ALL_PRESETS: List<String> = listOf(
        PRESET_FLAT,
        PRESET_BASS_BOOST,
        PRESET_VOCAL,
        PRESET_TREBLE,
        PRESET_ROCK,
        PRESET_CLASSICAL,
        PRESET_CUSTOM
    )

    fun getGainsForPreset(preset: String, customGains: List<Int> = emptyList()): List<Int> {
        return when (preset) {
            PRESET_BASS_BOOST -> listOf(6, 5, 4, 2, 0, 0, 0, 0, 0, 0)
            PRESET_VOCAL -> listOf(-2, -1, 0, 2, 5, 5, 3, 0, -1, -2)
            PRESET_TREBLE -> listOf(0, 0, 0, 0, 0, 1, 3, 5, 6, 7)
            PRESET_ROCK -> listOf(5, 4, 2, -1, -2, 0, 2, 4, 5, 6)
            PRESET_CLASSICAL -> listOf(4, 3, 2, 1, -1, -1, 0, 2, 3, 4)
            PRESET_CUSTOM -> if (customGains.size == 10) customGains else listOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0)
            else -> listOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0) // Flat
        }
    }

    fun cyclePreset(current: String): String {
        return when (current) {
            PRESET_FLAT -> PRESET_BASS_BOOST
            PRESET_BASS_BOOST -> PRESET_VOCAL
            PRESET_VOCAL -> PRESET_TREBLE
            PRESET_TREBLE -> PRESET_ROCK
            PRESET_ROCK -> PRESET_CLASSICAL
            else -> PRESET_FLAT
        }
    }
}
