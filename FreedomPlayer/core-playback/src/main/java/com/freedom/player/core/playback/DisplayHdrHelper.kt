package com.freedom.player.core.playback

import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.PixelFormat
import android.os.Build
import android.util.Log
import android.view.Display
import android.view.WindowManager
import `is`.xyz.mpv.MPVLib

data class VideoHdrInfo(
    val isHdr: Boolean,
    val formatName: String, // "HDR10", "HDR10+", "HLG", "Dolby Vision", "SDR"
    val gamma: String? = null,
    val primaries: String? = null,
    val signalPeakNits: Double? = null
)

object DisplayHdrHelper {
    private const val TAG = "DisplayHdrHelper"

    /**
     * Checks whether the current physical display supports High Dynamic Range (HDR).
     * Validates both OS level HDR capability flag (API 26+) and supported HDR types (API 24+).
     */
    fun isDisplayHdrSupported(context: Context): Boolean {
        return try {
            val display = getDisplay(context) ?: return false

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (display.isHdr) return true
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                val hdrCapabilities = display.hdrCapabilities
                val types = hdrCapabilities?.supportedHdrTypes
                if (types != null && types.isNotEmpty()) {
                    return true
                }
            }

            false
        } catch (e: Exception) {
            Log.w(TAG, "Failed to query display HDR capabilities", e)
            false
        }
    }

    /**
     * Retrieves the display's desired maximum luminance in nits (cd/m²), if reported by the hardware.
     */
    fun getDisplayMaxLuminance(context: Context): Float? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                val display = getDisplay(context) ?: return null
                val caps = display.hdrCapabilities ?: return null
                val maxLum = caps.desiredMaxLuminance
                if (maxLum > 0f) maxLum else null
            } else {
                null
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to query max luminance", e)
            null
        }
    }

    /**
     * Determines optimal surface pixel format for video rendering.
     * Uses 10-bit RGBA_1010102 on API 33+ or RGBA_F16 on API 26-32 when display supports HDR.
     * Gracefully falls back to standard RGBX_8888 on SDR displays.
     */
    fun getOptimalSurfaceFormat(isDisplayHdr: Boolean): Int {
        if (!isDisplayHdr) {
            return PixelFormat.RGBX_8888
        }
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> PixelFormat.RGBA_1010102
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> PixelFormat.RGBA_F16
            else -> PixelFormat.RGBX_8888
        }
    }

    /**
     * Inspects active MPV video stream parameters and demuxer tracks to detect HDR transfer characteristics
     * (PQ, SMPTE 2084, HLG, Dolby Vision), wide color gamut (BT.2020), signal peak luminance, and 10-bit depth.
     */
    fun detectVideoHdr(): VideoHdrInfo {
        return try {
            val gamma = runCatching { MPVLib.getPropertyString("video-params/gamma") }.getOrNull()?.lowercase()?.trim()
            val primaries = runCatching { MPVLib.getPropertyString("video-params/primaries") }.getOrNull()?.lowercase()?.trim()
            val colormatrix = runCatching { MPVLib.getPropertyString("video-params/colormatrix") }.getOrNull()?.lowercase()?.trim()
            val sigPeak = runCatching { MPVLib.getPropertyDouble("video-params/sig-peak") }.getOrNull()
            val pixelFormat = runCatching { MPVLib.getPropertyString("video-params/pixelformat") }.getOrNull()?.lowercase()?.trim()
            val videoFormat = runCatching { MPVLib.getPropertyString("video-format") }.getOrNull()?.lowercase()?.trim()

            // Demuxer track-level fallback inspection (available immediately on file load before first frame is decoded)
            var demuxPixelFormat: String? = null
            var demuxCodec: String? = null
            val trackCount = runCatching { MPVLib.getPropertyInt("track-list/count") ?: 0 }.getOrDefault(0)
            for (i in 0 until trackCount) {
                val type = runCatching { MPVLib.getPropertyString("track-list/$i/type") }.getOrNull()
                if (type == "video") {
                    demuxPixelFormat = runCatching { MPVLib.getPropertyString("track-list/$i/demux-pixelformat") }.getOrNull()?.lowercase()?.trim()
                    demuxCodec = runCatching { MPVLib.getPropertyString("track-list/$i/codec") }.getOrNull()?.lowercase()?.trim()
                    break
                }
            }

            val isPq = gamma == "pq" || gamma == "smpte2084" || gamma == "st2084" || gamma?.contains("2084") == true
            val isHlg = gamma == "hlg" || gamma == "arib-std-b67" || gamma?.contains("hlg") == true
            val isBt2020 = primaries == "bt.2020" || primaries == "bt2020" || colormatrix?.contains("2020") == true
            val is10BitOrHigher = (pixelFormat ?: demuxPixelFormat)?.let {
                it.contains("10") || it.contains("12") || it.contains("p10") || it.contains("10le") || it.contains("p010")
            } ?: false
            val isDolbyVision = videoFormat?.startsWith("dv") == true || videoFormat?.startsWith("dovi") == true ||
                    demuxCodec?.startsWith("dv") == true || demuxCodec?.startsWith("dovi") == true
            val hasHdrPeak = sigPeak != null && sigPeak > 1.05

            when {
                isDolbyVision -> VideoHdrInfo(
                    isHdr = true,
                    formatName = "Dolby Vision",
                    gamma = gamma,
                    primaries = primaries,
                    signalPeakNits = sigPeak
                )
                isPq -> {
                    val isHdr10Plus = videoFormat?.contains("hdr10+") == true || demuxCodec?.contains("hdr10+") == true
                    VideoHdrInfo(
                        isHdr = true,
                        formatName = if (isHdr10Plus) "HDR10+" else "HDR10",
                        gamma = gamma,
                        primaries = primaries,
                        signalPeakNits = sigPeak
                    )
                }
                isHlg -> VideoHdrInfo(
                    isHdr = true,
                    formatName = "HLG",
                    gamma = gamma,
                    primaries = primaries,
                    signalPeakNits = sigPeak
                )
                hasHdrPeak -> VideoHdrInfo(
                    isHdr = true,
                    formatName = "HDR10",
                    gamma = gamma,
                    primaries = primaries,
                    signalPeakNits = sigPeak
                )
                isBt2020 && is10BitOrHigher -> VideoHdrInfo(
                    isHdr = true,
                    formatName = "HDR (BT.2020)",
                    gamma = gamma,
                    primaries = primaries,
                    signalPeakNits = sigPeak
                )
                else -> VideoHdrInfo(
                    isHdr = false,
                    formatName = "SDR",
                    gamma = gamma,
                    primaries = primaries,
                    signalPeakNits = sigPeak
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to detect video HDR params", e)
            VideoHdrInfo(isHdr = false, formatName = "SDR")
        }
    }

    /**
     * Determines optimal window color mode:
     * - Android 8.0+ (API 26+): ActivityInfo.COLOR_MODE_HDR (2) - signals OS WindowManager and SurfaceFlinger
     *   to engage hardware HDR panel switching and wide color gamut without SDR UI clipping.
     * - Default / SDR: ActivityInfo.COLOR_MODE_DEFAULT (0)
     */
    fun getOptimalHdrColorMode(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ActivityInfo.COLOR_MODE_HDR
        } else {
            ActivityInfo.COLOR_MODE_DEFAULT
        }
    }

    /**
     * Dynamically configures MPV options and runtime properties for HDR passthrough or SDR fallback.
     */
    fun configureMpvHdr(
        isHdrVideo: Boolean,
        isDisplayHdr: Boolean,
        displayMaxLuminance: Float? = null
    ) {
        try {
            if (isHdrVideo && isDisplayHdr) {
                // Pass native HDR gamut & transfer curve directly to the 10-bit EGL surface
                MPVLib.setOptionString("target-colorspace-hint", "yes")
                MPVLib.setPropertyString("target-colorspace-hint", "yes")
                MPVLib.setPropertyString("target-trc", "auto")
                MPVLib.setPropertyString("target-prim", "auto")
                if (displayMaxLuminance != null && displayMaxLuminance > 100f) {
                    MPVLib.setPropertyString("target-peak", displayMaxLuminance.toInt().toString())
                } else {
                    MPVLib.setPropertyString("target-peak", "auto")
                }
                MPVLib.setPropertyString("tone-mapping", "auto")
                Log.i(TAG, "MPV HDR output engaged: target-colorspace-hint=yes, peak=${displayMaxLuminance ?: "auto"}")
            } else {
                // SDR mode or Fallback on SDR display: MPV tone-maps cleanly without blowout
                MPVLib.setOptionString("target-colorspace-hint", "no")
                MPVLib.setPropertyString("target-colorspace-hint", "no")
                MPVLib.setPropertyString("target-trc", "auto")
                MPVLib.setPropertyString("target-prim", "auto")
                MPVLib.setPropertyString("target-peak", "auto")
                MPVLib.setPropertyString("tone-mapping", "auto")
                Log.d(TAG, "MPV standard SDR/fallback output engaged: target-colorspace-hint=no")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to configure MPV HDR properties", e)
        }
    }

    private fun getDisplay(context: Context): Display? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { context.display }.getOrNull()
        } else {
            null
        } ?: runCatching {
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            @Suppress("DEPRECATION")
            wm?.defaultDisplay
        }.getOrNull()
    }
}
