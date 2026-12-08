package com.freedom.player.feature.player

import com.freedom.player.core.data.AppSettings
import `is`.xyz.mpv.MPVLib

/**
 * Single source of truth for subtitle geometry calculations and MPV property synchronization.
 * Ensures Settings, 3-dot Menu, and SubtitleDialog never overwrite or drift from one another.
 */
internal object SubtitleStyleEngine {

    const val LIFT_MODE_AUTO = "auto"
    const val LIFT_MODE_MANUAL = "manual"
    const val BOX_STYLE_CLASSIC = "classic"
    const val BOX_STYLE_PILL = "pill"

    private val BITMAP_SUB_CODECS = setOf(
        "hdmv_pgs_subtitle",
        "pgssub",
        "dvd_subtitle",
        "dvdsub",
        "dvb_subtitle",
        "dvbsub",
        "xsub",
        "arib_caption"
    )

    fun isBitmapOrPreservedAss(codec: String?, assOverride: String): Boolean {
        val c = codec?.lowercase()?.trim().orEmpty()
        if (c.isEmpty()) return false
        if (c in BITMAP_SUB_CODECS || c.contains("pgs") || c.contains("dvd_sub") || c.contains("dvb_sub")) {
            return true
        }
        if ((c == "ass" || c == "ssa") && assOverride == "no") {
            return true
        }
        return false
    }

    fun shouldUseComposePillOverlay(settings: AppSettings, isBitmapOrPreservedAss: Boolean): Boolean {
        return settings.subtitleBoxStyle == BOX_STYLE_PILL && !isBitmapOrPreservedAss
    }

    fun computeEffectiveSubScale(baseScale: Float, inState2: Boolean): Double {
        val clamped = baseScale.coerceIn(0.5f, 2.0f).toDouble()
        return if (inState2) clamped * 0.85 else clamped
    }

    fun computeDynamicMarginY(
        baselineMarginY: Int,
        liftEnabled: Boolean,
        liftMode: String,
        manualLiftAmount: Int,
        controlsVisible: Boolean,
        isPortrait: Boolean,
        panelOpen: Boolean,
        screenWidthDp: Float,
        screenHeightDp: Float,
        videoAspectRatio: Float?,
        bottomControlsHeightDp: Float
    ): Int {
        if (!liftEnabled || !controlsVisible) {
            return baselineMarginY
        }

        if (liftMode == LIFT_MODE_MANUAL) {
            return (baselineMarginY + manualLiftAmount.coerceIn(0, 250))
                .coerceIn(baselineMarginY, 350)
        }

        val inState2 = isPortrait && panelOpen
        if (inState2) {
            val state2VideoHDp = (screenWidthDp / (videoAspectRatio ?: (16f / 9f))).coerceIn(180f, 260f)
            val baselineDp = baselineMarginY * (state2VideoHDp / 720f)
            val requiredClearanceDp = (38f - baselineDp).coerceAtLeast(0f)
            val deltaMpv = (requiredClearanceDp * (720f / state2VideoHDp)).toInt()
            return (baselineMarginY + deltaMpv).coerceIn(baselineMarginY, 220)
        }

        val screenWDp = if (isPortrait) screenWidthDp else maxOf(screenWidthDp, screenHeightDp)
        val screenHDp = if (isPortrait) screenHeightDp else minOf(screenWidthDp, screenHeightDp)
        val videoRatio = videoAspectRatio ?: (16f / 9f)

        val screenRatio = if (screenHDp > 0f) screenWDp / screenHDp else (16f / 9f)
        val renderedVideoHDp = if (videoRatio > 0f && screenRatio < videoRatio) {
            (screenWDp / videoRatio).coerceAtMost(screenHDp)
        } else {
            screenHDp
        }
        val bottomLetterboxDp = ((screenHDp - renderedVideoHDp) / 2f).coerceAtLeast(0f)
        val effectiveControlsHeightDp = if (bottomControlsHeightDp > 0f) bottomControlsHeightDp else 44f
        val baselineAboveVideoBottomDp = baselineMarginY * (renderedVideoHDp / 720f)
        val currentSubBottomFromScreenDp = bottomLetterboxDp + baselineAboveVideoBottomDp
        val requiredSubBottomFromScreenDp = effectiveControlsHeightDp + 9f
        val overlapDp = (requiredSubBottomFromScreenDp - currentSubBottomFromScreenDp).coerceAtLeast(0f)
        val deltaMpv = if (renderedVideoHDp > 0f) {
            (overlapDp * (720f / renderedVideoHDp)).toInt()
        } else {
            0
        }

        return (baselineMarginY + deltaMpv).coerceIn(baselineMarginY, 220)
    }

    fun applyToMpv(
        settings: AppSettings,
        inState2: Boolean,
        applyMarginY: Boolean = false,
        isBitmapOrPreservedAss: Boolean = false
    ) {
        MPVLib.setPropertyInt("sub-pos", settings.subtitlePosition)
        if (applyMarginY) {
            MPVLib.setPropertyInt("sub-margin-y", settings.subtitleMarginY)
        }
        MPVLib.setPropertyInt("sub-font-size", settings.subtitleFontSize)
        MPVLib.setPropertyDouble("sub-scale", computeEffectiveSubScale(settings.subtitleScale, inState2))
        MPVLib.setPropertyString("sub-bold", if (settings.subtitleBold) "yes" else "no")
        val align = settings.subtitleAlignment.lowercase()
        MPVLib.setPropertyString(
            "sub-align-x",
            if (align in listOf("left", "center", "right")) align else "center"
        )
        MPVLib.setPropertyString("sub-use-margins", if (settings.subtitleFitToVideo) "no" else "yes")

        if (shouldUseComposePillOverlay(settings, isBitmapOrPreservedAss)) {
            // Keep MPV subtitle decoding active so sub-text continues emitting,
            // while hiding MPV's own rasterized glyphs so the Compose Rounded Pill draws cleanly.
            MPVLib.setPropertyString("sub-border-style", "outline-and-shadow")
            MPVLib.setPropertyString("sub-color", "#00000000")
            MPVLib.setPropertyString("sub-border-color", "#00000000")
            MPVLib.setPropertyString("sub-shadow-color", "#00000000")
            MPVLib.setPropertyString("sub-back-color", "#00000000")
            MPVLib.setPropertyDouble("sub-border-size", 0.0)
            MPVLib.setPropertyDouble("sub-shadow-offset", 0.0)
            MPVLib.setPropertyString("sub-ass-override", "force")
        } else {
            MPVLib.setPropertyString("sub-color", settings.subtitleTextColor)
            val borderSize = if (settings.subtitleBorderEnabled) settings.subtitleBorderSize.coerceIn(1, 6).toDouble() else 0.0
            val opacity = settings.subtitleBackgroundOpacity.coerceIn(0, 100)
            if (opacity > 0) {
                val alphaHex = String.format("%02X", ((opacity / 100f) * 255).toInt().coerceIn(0, 255))
                MPVLib.setPropertyString("sub-border-style", "opaque-box")
                MPVLib.setPropertyDouble("sub-border-size", borderSize)
                MPVLib.setPropertyInt("sub-shadow-offset", 4)
                MPVLib.setPropertyString("sub-back-color", "#000000$alphaHex")
                MPVLib.setPropertyString("sub-ass-override", "force")
            } else {
                MPVLib.setPropertyString("sub-border-style", "outline-and-shadow")
                MPVLib.setPropertyDouble("sub-border-size", borderSize)
                MPVLib.setPropertyDouble("sub-shadow-offset", if (settings.subtitleShadowEnabled) 1.5 else 0.0)
                MPVLib.setPropertyString("sub-shadow-color", "#000000B0")
                MPVLib.setPropertyString("sub-border-color", "#000000D0")
                MPVLib.setPropertyString("sub-back-color", "#00000000")
                MPVLib.setPropertyString("sub-ass-override", settings.subtitleAssOverride)
            }
        }

        if (settings.subtitleEncoding != "auto") {
            MPVLib.setPropertyString("sub-codepage", settings.subtitleEncoding)
        }
    }
}
