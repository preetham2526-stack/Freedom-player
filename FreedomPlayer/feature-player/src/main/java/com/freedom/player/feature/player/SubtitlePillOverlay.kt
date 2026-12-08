package com.freedom.player.feature.player

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.data.AppSettings

/**
 * Compose Rounded Pill subtitle renderer.
 * Active only when [AppSettings.subtitleBoxStyle] == "pill" and the current track is not
 * bitmap (PGS/VobSub) or preserved ASS. All sizing, color, alignment, vertical position,
 * and Auto/Manual jump height are driven by the unified [AppSettings] & [SubtitleStyleEngine].
 */
@Composable
internal fun SubtitlePillOverlay(
    state: PlayerState,
    settings: AppSettings,
    isInPipMode: Boolean,
    modifier: Modifier = Modifier
) {
    if (!state.subtitlesEnabled ||
        state.isCasting ||
        !SubtitleStyleEngine.shouldUseComposePillOverlay(settings, state.isBitmapOrPreservedAssSub)
    ) {
        return
    }

    val cleanText = state.activeSubText
        .replace(Regex("\\{[^}]*\\}"), "")
        .trim()
    if (cleanText.isBlank()) return

    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val isPortrait = state.orientationMode == PlayerOrientationMode.PORTRAIT ||
            configuration.orientation == android.content.res.Configuration.ORIENTATION_PORTRAIT
    val inState2 = isPortrait && state.panelOpen

    val controlsHeightDp = if (state.bottomControlsHeightPx > 0) {
        with(density) { state.bottomControlsHeightPx.toDp().value }
    } else {
        0f
    }

    val dynamicMarginMpv = SubtitleStyleEngine.computeDynamicMarginY(
        baselineMarginY = settings.subtitleMarginY,
        liftEnabled = state.liftSubtitlesAboveControls,
        liftMode = state.subtitleLiftMode,
        manualLiftAmount = state.subtitleManualLiftAmount,
        controlsVisible = state.controlsVisible && !isInPipMode,
        isPortrait = isPortrait,
        panelOpen = state.panelOpen,
        screenWidthDp = configuration.screenWidthDp.toFloat(),
        screenHeightDp = configuration.screenHeightDp.toFloat(),
        videoAspectRatio = state.videoAspectRatio,
        bottomControlsHeightDp = controlsHeightDp
    )

    val textColor = runCatching {
        Color(android.graphics.Color.parseColor(settings.subtitleTextColor))
    }.getOrDefault(Color.White)

    val pillAlpha = (settings.subtitleBackgroundOpacity / 100f).coerceIn(0f, 0.96f)
    val radiusPercent = settings.subtitlePillRadiusPercent.coerceIn(0, 50)

    val scaleFactor = SubtitleStyleEngine.computeEffectiveSubScale(settings.subtitleScale, inState2).toFloat()
    val pipScale = if (isInPipMode) 0.55f else 1.0f
    val fontSizeSp = (settings.subtitleFontSize * 0.42f * scaleFactor * pipScale).coerceIn(9f, 38f)

    val horizontalAlign = when (settings.subtitleAlignment.lowercase()) {
        "left" -> Alignment.Start
        "right" -> Alignment.End
        else -> Alignment.CenterHorizontally
    }
    val textAlign = when (settings.subtitleAlignment.lowercase()) {
        "left" -> TextAlign.Start
        "right" -> TextAlign.End
        else -> TextAlign.Center
    }

    val boxAlignment = when {
        settings.subtitlePosition <= 20 -> when (horizontalAlign) {
            Alignment.Start -> Alignment.TopStart
            Alignment.End -> Alignment.TopEnd
            else -> Alignment.TopCenter
        }
        settings.subtitlePosition <= 65 -> when (horizontalAlign) {
            Alignment.Start -> Alignment.CenterStart
            Alignment.End -> Alignment.CenterEnd
            else -> Alignment.Center
        }
        else -> when (horizontalAlign) {
            Alignment.Start -> Alignment.BottomStart
            Alignment.End -> Alignment.BottomEnd
            else -> Alignment.BottomCenter
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize()
    ) {
        val containerHeightDp = maxHeight.value.coerceAtLeast(120f)
        val containerWidthDp = maxWidth.value.coerceAtLeast(160f)

        val rawMarginDp = (dynamicMarginMpv / 720f) * containerHeightDp
        val clampedMarginDp = rawMarginDp.coerceIn(6f, containerHeightDp * 0.65f)
        val animatedMarginDp by animateDpAsState(
            targetValue = clampedMarginDp.dp,
            animationSpec = tween(durationMillis = 160),
            label = "pill_sub_margin"
        )

        val padH = if (inState2 || isInPipMode) 10.dp else 14.dp
        val padV = if (inState2 || isInPipMode) 4.dp else 6.dp
        val shape = RoundedCornerShape(percent = radiusPercent)

        val outerPadding = when {
            settings.subtitlePosition <= 20 -> Modifier.padding(
                top = animatedMarginDp,
                start = 16.dp,
                end = 16.dp
            )
            settings.subtitlePosition <= 65 -> Modifier.padding(horizontal = 16.dp)
            else -> Modifier.padding(
                bottom = animatedMarginDp,
                start = 16.dp,
                end = 16.dp
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(outerPadding),
            contentAlignment = boxAlignment
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = (containerWidthDp * 0.90f).dp)
                    .clip(shape)
                    .background(Color.Black.copy(alpha = pillAlpha), shape)
                    .border(
                        width = 0.75.dp,
                        color = Color.White.copy(alpha = (pillAlpha * 0.22f).coerceIn(0.06f, 0.22f)),
                        shape = shape
                    )
                    .padding(horizontal = padH, vertical = padV)
            ) {
                BasicText(
                    text = cleanText,
                    style = TextStyle(
                        color = textColor,
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * 1.28f).sp,
                        fontWeight = if (settings.subtitleBold) FontWeight.Bold else FontWeight.Medium,
                        textAlign = textAlign,
                        shadow = if (settings.subtitleShadowEnabled) {
                            Shadow(
                                color = Color.Black.copy(alpha = 0.75f),
                                offset = Offset(1f, 1.5f),
                                blurRadius = 3f
                            )
                        } else {
                            null
                        }
                    )
                )
            }
        }
    }
}
