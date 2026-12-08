package com.freedom.player.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.freedom.player.core.data.StudioLayoutConfig
import kotlin.math.pow

internal data class LandscapeVideoBarInsets(
    val leftBarDp: Float,
    val rightBarDp: Float,
    val topBarDp: Float,
    val bottomBarDp: Float
)

/**
 * Resolves exact black-bar insets for Landscape Ambient Glow.
 * Primary source: live MPV `osd-dimensions` margins (`ml`, `mr`, `mt`, `mb`), which accurately
 * reflect all modes including `100%` unscaled, `FIT`, `16:9`, `4:3`, `21:9`, `CROP`, `STRETCH`,
 * and `video-zoom`.
 * Silent fallback: `computeLandscapeVideoBarInsets(...)` before the first frame or in unit tests.
 */
internal fun resolveLandscapeVideoBarInsets(
    containerWidthDp: Float,
    containerHeightDp: Float,
    density: Float,
    mpvOsdWidthPx: Int,
    mpvOsdHeightPx: Int,
    mpvMarginLeftPx: Int,
    mpvMarginRightPx: Int,
    mpvMarginTopPx: Int,
    mpvMarginBottomPx: Int,
    aspectMode: AspectMode,
    videoAspectRatio: Float?,
    videoZoom: Double,
    fullWidthDp: Float? = null
): LandscapeVideoBarInsets {
    if (mpvOsdWidthPx > 0 && mpvOsdHeightPx > 0 && density > 0f && containerWidthDp > 0f && containerHeightDp > 0f) {
        val squeezeScale = if (fullWidthDp != null && fullWidthDp > containerWidthDp && fullWidthDp > 0f) {
            (containerWidthDp / fullWidthDp).coerceIn(0.1f, 1f)
        } else 1f
        val leftDp = (mpvMarginLeftPx / density).coerceAtLeast(0f) * squeezeScale
        val rightDp = (mpvMarginRightPx / density).coerceAtLeast(0f) * squeezeScale
        val rawTopDp = (mpvMarginTopPx / density).coerceAtLeast(0f)
        val rawBottomDp = (mpvMarginBottomPx / density).coerceAtLeast(0f)
        val squeezeVerticalOffset = (containerHeightDp * (1f - squeezeScale)) / 2f
        val topDp = rawTopDp * squeezeScale + squeezeVerticalOffset
        val bottomDp = rawBottomDp * squeezeScale + squeezeVerticalOffset
        return LandscapeVideoBarInsets(
            leftBarDp = leftDp,
            rightBarDp = rightDp,
            topBarDp = topDp,
            bottomBarDp = bottomDp
        )
    }
    return computeLandscapeVideoBarInsets(
        containerWidthDp = containerWidthDp,
        containerHeightDp = containerHeightDp,
        aspectMode = aspectMode,
        videoAspectRatio = videoAspectRatio,
        videoZoom = videoZoom,
        fullWidthDp = fullWidthDp
    )
}

/**
 * Computes the exact black pillarbox/letterbox bar sizes (in dp) around the rendered MPV video
 * frame inside a Landscape container, matching MPV's keepaspect / panscan / video-zoom behavior.
 */
internal fun computeLandscapeVideoBarInsets(
    containerWidthDp: Float,
    containerHeightDp: Float,
    aspectMode: AspectMode,
    videoAspectRatio: Float?,
    videoZoom: Double,
    fullWidthDp: Float? = null
): LandscapeVideoBarInsets {
    if (containerWidthDp <= 0f || containerHeightDp <= 0f) {
        return LandscapeVideoBarInsets(0f, 0f, 0f, 0f)
    }
    if (!aspectMode.keepAspect || aspectMode.panscan >= 1.0 || aspectMode.unscaled) {
        return LandscapeVideoBarInsets(0f, 0f, 0f, 0f)
    }
    val effectiveRatio = (aspectMode.ratio ?: videoAspectRatio)?.takeIf { it > 0.01f }
        ?: return LandscapeVideoBarInsets(0f, 0f, 0f, 0f)

    // When Landscape sidebar is open in squeeze mode, FreedomVideoSurface scales proportionally
    // from fullWidthDp -> containerWidthDp (scaling both X and Y by squeezeScale).
    val squeezeScale = if (fullWidthDp != null && fullWidthDp > containerWidthDp && fullWidthDp > 0f) {
        (containerWidthDp / fullWidthDp).coerceIn(0.1f, 1f)
    } else 1f
    val unSqueezedWidthDp = if (squeezeScale < 1f) fullWidthDp!! else containerWidthDp

    val containerRatio = unSqueezedWidthDp / containerHeightDp
    val baseVideoW: Float
    val baseVideoH: Float
    if (effectiveRatio > containerRatio) {
        baseVideoW = unSqueezedWidthDp
        baseVideoH = unSqueezedWidthDp / effectiveRatio
    } else {
        baseVideoH = containerHeightDp
        baseVideoW = containerHeightDp * effectiveRatio
    }

    val zoomScale = 2.0.pow(videoZoom).toFloat().coerceAtLeast(0.25f)
    val scaledW = (baseVideoW * zoomScale * squeezeScale).coerceAtMost(containerWidthDp)
    val scaledH = (baseVideoH * zoomScale * squeezeScale).coerceAtMost(containerHeightDp)

    val horizontalBar = ((containerWidthDp - scaledW) / 2f).coerceAtLeast(0f)
    val verticalBar = ((containerHeightDp - scaledH) / 2f).coerceAtLeast(0f)

    return LandscapeVideoBarInsets(
        leftBarDp = horizontalBar,
        rightBarDp = horizontalBar,
        topBarDp = verticalBar,
        bottomBarDp = verticalBar
    )
}

/**
 * Resolves the independent static Compose [Color] for Studio Ambient Glow.
 * Never influenced by `playerAccent`.
 */
internal fun resolveStudioAmbientGlowColor(config: StudioLayoutConfig): Color {
    val glowColorHex = config.resolveAmbientGlowHex()
    return runCatching {
        Color(android.graphics.Color.parseColor(glowColorHex))
    }.getOrDefault(Color(0xFF4FC3F7))
}

/**
 * Visibility gate + renderer for Landscape-only Studio Ambient Glow.
 */
@Composable
internal fun RenderStudioAmbientGlowIfEnabled(
    config: StudioLayoutConfig,
    controlsVisible: Boolean,
    aspectMode: AspectMode,
    videoAspectRatio: Float?,
    videoZoom: Double,
    mpvOsdWidthPx: Int = 0,
    mpvOsdHeightPx: Int = 0,
    mpvMarginLeftPx: Int = 0,
    mpvMarginRightPx: Int = 0,
    mpvMarginTopPx: Int = 0,
    mpvMarginBottomPx: Int = 0,
    fullWidthDp: Float? = null,
    modifier: Modifier = Modifier
) {
    if (!config.ambientGlowEnabled) return
    val shouldRenderGlow = when (config.ambientGlowVisibility) {
        "controls_only" -> controlsVisible
        "playback_only" -> !controlsVisible
        else -> true // "always"
    }
    if (shouldRenderGlow) {
        RenderStudioAmbientGlow(
            config = config,
            aspectMode = aspectMode,
            videoAspectRatio = videoAspectRatio,
            videoZoom = videoZoom,
            mpvOsdWidthPx = mpvOsdWidthPx,
            mpvOsdHeightPx = mpvOsdHeightPx,
            mpvMarginLeftPx = mpvMarginLeftPx,
            mpvMarginRightPx = mpvMarginRightPx,
            mpvMarginTopPx = mpvMarginTopPx,
            mpvMarginBottomPx = mpvMarginBottomPx,
            fullWidthDp = fullWidthDp,
            modifier = modifier
        )
    }
}

/**
 * Landscape-only static single-color uniform flat wash Ambient Glow (Bias Lighting).
 * Strictly bounded to the black pillarbox/letterbox bars outside the video frame.
 */
@Composable
internal fun RenderStudioAmbientGlow(
    config: StudioLayoutConfig,
    aspectMode: AspectMode,
    videoAspectRatio: Float?,
    videoZoom: Double,
    mpvOsdWidthPx: Int = 0,
    mpvOsdHeightPx: Int = 0,
    mpvMarginLeftPx: Int = 0,
    mpvMarginRightPx: Int = 0,
    mpvMarginTopPx: Int = 0,
    mpvMarginBottomPx: Int = 0,
    fullWidthDp: Float? = null,
    modifier: Modifier = Modifier
) {
    if (!config.ambientGlowEnabled) return

    val baseColor = resolveStudioAmbientGlowColor(config = config)
    val intensity = config.ambientGlowIntensity.coerceIn(0.10f, 0.70f)
    val washColor = baseColor.copy(alpha = intensity)
    val density = LocalDensity.current.density

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val bars = resolveLandscapeVideoBarInsets(
            containerWidthDp = maxWidth.value,
            containerHeightDp = maxHeight.value,
            density = density,
            mpvOsdWidthPx = mpvOsdWidthPx,
            mpvOsdHeightPx = mpvOsdHeightPx,
            mpvMarginLeftPx = mpvMarginLeftPx,
            mpvMarginRightPx = mpvMarginRightPx,
            mpvMarginTopPx = mpvMarginTopPx,
            mpvMarginBottomPx = mpvMarginBottomPx,
            aspectMode = aspectMode,
            videoAspectRatio = videoAspectRatio,
            videoZoom = videoZoom,
            fullWidthDp = fullWidthDp
        )

        val renderSides = config.ambientGlowTarget == "sides" || config.ambientGlowTarget !in listOf("sides", "letterbox")
        val renderLetterbox = config.ambientGlowTarget == "letterbox" || config.ambientGlowTarget !in listOf("sides", "letterbox")

        val hasLeftGlow = renderSides && bars.leftBarDp > 1f
        val hasRightGlow = renderSides && bars.rightBarDp > 1f
        val hasTopGlow = renderLetterbox && bars.topBarDp > 1f
        val hasBottomGlow = renderLetterbox && bars.bottomBarDp > 1f

        if (!hasLeftGlow && !hasRightGlow && !hasTopGlow && !hasBottomGlow) {
            return@BoxWithConstraints
        }

        val topBottomStartPad = if (hasLeftGlow) bars.leftBarDp.dp else 0.dp
        val topBottomEndPad = if (hasRightGlow) bars.rightBarDp.dp else 0.dp

        Box(modifier = Modifier.fillMaxSize().testTag("studio_ambient_glow")) {
            if (hasLeftGlow) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxHeight()
                        .width(bars.leftBarDp.dp)
                        .background(washColor)
                )
            }

            if (hasRightGlow) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .width(bars.rightBarDp.dp)
                        .background(washColor)
                )
            }

            if (hasTopGlow) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(start = topBottomStartPad, end = topBottomEndPad)
                        .fillMaxWidth()
                        .height(bars.topBarDp.dp)
                        .background(washColor)
                )
            }

            if (hasBottomGlow) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(start = topBottomStartPad, end = topBottomEndPad)
                        .fillMaxWidth()
                        .height(bars.bottomBarDp.dp)
                        .background(washColor)
                )
            }
        }
    }
}
