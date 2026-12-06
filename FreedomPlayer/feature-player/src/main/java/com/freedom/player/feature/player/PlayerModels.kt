package com.freedom.player.feature.player

import androidx.compose.runtime.Immutable

enum class PlayerOrientationMode { LANDSCAPE, PORTRAIT }

/**
 * Aspect ratio modes for video rendering.
 *
 * Mode | mpv forced ratio | panscan | keepaspect | unscaled | Result
 * -----|------------------|---------|------------|----------|-------
 * ORIGINAL | -1 (source) | 0.0 | yes | no | Pixel-perfect source aspect ratio with black bars
 * FIT_SCREEN | -1 (source) | 0.0 | yes | no | Scaled to touch both edges without cropping
 * CROP | -1 (source) | 1.0 | yes | no | Zoomed to completely fill screen, cropping excess
 * STRETCH | -1 (source) | 0.0 | no | no | Anamorphic stretch to fill every screen pixel
 * RATIO_16_9 | 16:9 | 0.0 | no | no | Forced 16:9 widescreen format
 * RATIO_4_3 | 4:3 | 0.0 | no | no | Forced 4:3 classic TV academy format
 * RATIO_1_1 | 1:1 | 0.0 | no | no | Forced 1:1 square aspect ratio
 */
enum class AspectMode(
    val label: String,
    val description: String,
    val mpvAspect: String,       // "-1" (container/original), "16:9", "4:3", "21:9"
    val panscan: Double,         // 0.0 or 1.0 (for crop/zoom)
    val keepAspect: Boolean,     // true (keep) or false (stretch)
    val unscaled: Boolean,       // true (100% 1:1 pixel) or false
    val ratio: Float? = null
) {
    FIT("Fit to screen", "Best fit with original aspect ratio", "-1", 0.0, true, false, null),
    CROP("Crop", "Zoom to fill screen without black bars", "-1", 1.0, true, false, null),
    STRETCH("Stretch", "Fill entire screen, ignoring aspect ratio", "-1", 0.0, false, false, null),
    ORIGINAL_100("100%", "Display at original pixel size", "-1", 0.0, true, true, null),
    RATIO_16_9("16:9", "Force 16:9 widescreen", "16:9", 0.0, true, false, 16f / 9f),
    RATIO_4_3("4:3", "Force 4:3 standard TV", "4:3", 0.0, true, false, 4f / 3f),
    RATIO_21_9("21:9", "Force 21:9 cinema ultrawide", "21:9", 0.0, true, false, 21f / 9f);

    fun next(): AspectMode = entries[(ordinal + 1) % entries.size]

    companion object {
        val ORIGINAL = FIT
        val ZOOM = CROP
        val FILL = STRETCH
        val RATIO_1_1 = FIT
    }
}

enum class SleepTimerOption(val label: String, val minutes: Int) {
    OFF("Off", 0),
    MIN_15("15 Minutes", 15),
    MIN_30("30 Minutes", 30),
    MIN_45("45 Minutes", 45),
    MIN_60("60 Minutes", 60),
    END_OF_VIDEO("End of Video", -1)
}

@Immutable
data class MpvTrack(
    val id: Int,
    val type: String, // "audio" or "sub"
    val title: String,
    val lang: String,
    val isSelected: Boolean,
    val codec: String = "",
    val channels: Int = 2
)

@Immutable
data class MediaInfo(
    val fileName: String,
    val filePath: String,
    val fileSizeFormatted: String,
    val durationFormatted: String,
    val videoCodec: String,
    val resolution: String,
    val fps: String,
    val videoBitrate: String,
    val audioCodec: String,
    val audioSampleRate: String,
    val audioChannels: String,
    val containerFormat: String,
    val hdrType: String = "SDR"
)

@Immutable
data class PlaybackProgressSnapshot(
    val positionMs: Long,
    val durationMs: Long,
    val progress: Float
)

@Immutable
data class VideoAdjustmentSnapshot(
    val brightness: Int,
    val contrast: Int,
    val saturation: Int,
    val gamma: Int,
    val hue: Int = 0,
    val filterPreset: String = "off",
    val sharpen: Int,
    val filmGrain: Int,
    val denoise: String,
    val deband: Boolean,
    val rotate: Int,
    val isFlipped: Boolean
)

@Immutable
data class AudioEqSnapshot(
    val preset: String,
    val gains: List<Int>,
    val audioDelaySec: Double,
    val pitchCorrection: Boolean,
    val drc: Boolean,
    val volumeBoost: Boolean
)

@Immutable
data class SubtitleSnapshot(
    val subDelaySec: Double,
    val subPosition: Int,
    val subOpacity: Int,
    val subAssOverride: String,
    val currentSubTrackId: Int?,
    val subtitlesEnabled: Boolean
)
