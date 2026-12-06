package com.freedom.player.feature.player

import androidx.compose.runtime.*
import com.freedom.player.core.data.VideoFilterPresets
import com.freedom.player.core.data.VideoFilterProfile
import `is`.xyz.mpv.MPVLib
import kotlin.math.roundToInt

/**
 * High-performance video adjustment, texture shaders, orientation & geometry engine.
 */
@Stable
class PlayerVideoEngine(
    initialBrightness: Int,
    initialContrast: Int,
    initialSaturation: Int,
    initialGamma: Int,
    initialHue: Int = 0,
    initialFilterPreset: String = VideoFilterPresets.PRESET_OFF,
    initialSharpen: Int,
    initialFilmGrain: Int,
    initialDenoise: String,
    initialDeband: Boolean,
    private val showToast: (String) -> Unit
) {
    var videoRotate by mutableIntStateOf(0)
    var isFlippedHorizontally by mutableStateOf(false)

    var videoBrightness by mutableIntStateOf(initialBrightness)
    var videoContrast by mutableIntStateOf(initialContrast)
    var videoSaturation by mutableIntStateOf(initialSaturation)
    var videoGamma by mutableIntStateOf(initialGamma)
    var videoHue by mutableIntStateOf(initialHue)
    var videoFilterPreset by mutableStateOf(initialFilterPreset)
    var videoSharpen by mutableIntStateOf(initialSharpen)
    var videoFilmGrain by mutableIntStateOf(initialFilmGrain)
    var videoDenoise by mutableStateOf(initialDenoise)
    var videoDeband by mutableStateOf(initialDeband)

    var onVideoFilterPresetChanged: ((VideoFilterProfile) -> Unit)? = null
    var onVideoAdjustmentsChanged: ((contrast: Int, brightness: Int, gamma: Int, saturation: Int, hue: Int) -> Unit)? = null

    fun setVideoRotation(angle: Int) {
        val normalized = ((angle % 360) + 360) % 360
        videoRotate = normalized
        MPVLib.setPropertyInt("video-rotate", normalized)
        showToast("Rotation: ${normalized}°")
    }

    fun toggleHorizontalFlip() {
        isFlippedHorizontally = !isFlippedHorizontally
        if (isFlippedHorizontally) {
            MPVLib.command(arrayOf("vf", "add", "hflip"))
            showToast("Horizontal Flip: ON (Mirrored)")
        } else {
            MPVLib.command(arrayOf("vf", "remove", "hflip"))
            showToast("Horizontal Flip: OFF")
        }
    }

    fun resetRotationAndFlip(showFeedback: Boolean = true) {
        videoRotate = 0
        runCatching { MPVLib.setPropertyInt("video-rotate", 0) }
        isFlippedHorizontally = false
        runCatching { MPVLib.command(arrayOf("vf", "remove", "hflip")) }
        if (showFeedback) {
            showToast("Reset video rotation & flip")
        }
    }

    fun setBrightness(value: Int) {
        videoBrightness = value.coerceIn(-100, 100)
        MPVLib.setPropertyInt("brightness", videoBrightness)
    }

    fun setContrast(value: Int) {
        videoContrast = value.coerceIn(-100, 100)
        MPVLib.setPropertyInt("contrast", videoContrast)
    }

    fun setSaturation(value: Int) {
        videoSaturation = value.coerceIn(-100, 100)
        MPVLib.setPropertyInt("saturation", videoSaturation)
    }

    fun setGamma(value: Int) {
        videoGamma = value.coerceIn(-100, 100)
        MPVLib.setPropertyInt("gamma", videoGamma)
    }

    fun setHue(value: Int) {
        videoHue = value.coerceIn(-100, 100)
        MPVLib.setPropertyInt("hue", videoHue)
    }

    fun applyPreset(profile: VideoFilterProfile) {
        videoFilterPreset = profile.id
        setContrast(profile.contrast)
        setBrightness(profile.brightness)
        setGamma(profile.gamma)
        setSaturation(profile.saturation)
        setHue(profile.hue)
        showToast("Filter: ${profile.name}")
        onVideoFilterPresetChanged?.invoke(profile)
    }

    fun setSharpen(value: Int) {
        videoSharpen = value.coerceIn(-10, 10)
        MPVLib.setPropertyDouble("sharpen", videoSharpen.toDouble())
    }

    fun setFilmGrain(value: Int) {
        videoFilmGrain = value.coerceIn(0, 100)
        val grainVal = (videoFilmGrain * 2.56).roundToInt()
        MPVLib.setPropertyInt("deband-grain", grainVal)
        if (videoFilmGrain > 0) {
            MPVLib.setPropertyString("deband", "yes")
        } else if (!videoDeband) {
            MPVLib.setPropertyString("deband", "no")
        }
    }

    fun setDenoise(preset: String) {
        videoDenoise = preset
        when (preset) {
            "Light" -> MPVLib.command(arrayOf("vf", "set", "lavfi=[hqdn3d=luma_spatial=2:chroma_spatial=1.5:luma_tmp=3:chroma_tmp=2.5]"))
            "Medium" -> MPVLib.command(arrayOf("vf", "set", "lavfi=[hqdn3d=luma_spatial=4:chroma_spatial=3:luma_tmp=6:chroma_tmp=4.5]"))
            "High" -> MPVLib.command(arrayOf("vf", "set", "lavfi=[hqdn3d=luma_spatial=7:chroma_spatial=5:luma_tmp=9:chroma_tmp=7]"))
            else -> MPVLib.command(arrayOf("vf", "clr", ""))
        }
    }

    fun setDeband(enabled: Boolean) {
        videoDeband = enabled
        MPVLib.setPropertyString("deband", if (videoDeband || videoFilmGrain > 0) "yes" else "no")
    }

    fun resetVideoAdjustments() {
        videoFilterPreset = VideoFilterPresets.PRESET_OFF
        setBrightness(0)
        setContrast(0)
        setSaturation(0)
        setGamma(0)
        setHue(0)
        setSharpen(0)
        setFilmGrain(0)
        setDenoise("Off")
        setDeband(false)
        centerVideo()
        showToast("Video adjustments reset")
        onVideoFilterPresetChanged?.invoke(VideoFilterPresets.getProfile(VideoFilterPresets.PRESET_OFF))
    }

    fun centerVideo() {
        MPVLib.setPropertyDouble("video-pan-x", 0.0)
        MPVLib.setPropertyDouble("video-pan-y", 0.0)
        MPVLib.setPropertyDouble("video-zoom", 0.0)
    }

    fun toSnapshot(): VideoAdjustmentSnapshot = VideoAdjustmentSnapshot(
        brightness = videoBrightness,
        contrast = videoContrast,
        saturation = videoSaturation,
        gamma = videoGamma,
        hue = videoHue,
        filterPreset = videoFilterPreset,
        sharpen = videoSharpen,
        filmGrain = videoFilmGrain,
        denoise = videoDenoise,
        deband = videoDeband,
        rotate = videoRotate,
        isFlipped = isFlippedHorizontally
    )
}
