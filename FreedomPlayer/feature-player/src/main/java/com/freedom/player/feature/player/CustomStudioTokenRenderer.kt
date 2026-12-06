package com.freedom.player.feature.player

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.data.*
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.R
import com.freedom.player.core.ui.components.*
import com.freedom.player.core.ui.settings.StudioIconVariants


internal val LocalStudioIsHero = compositionLocalOf { false }
internal val LocalStudioLayoutConfig = compositionLocalOf { StudioLayoutConfig() }

/**
 * Transport-specific renderer with RowScope for edge-to-edge expandable seekbar.
 */
@Composable
internal fun RowScope.StudioTransportTokenRenderer(
    token: StudioToken,
    state: PlayerState,
    isGlass: Boolean,
    isMorphe: Boolean,
    onBack: () -> Unit = {},
    onSwitchToPortrait: () -> Unit,
    totalWidthDp: Float = 800f,
    fixedSpacerScale: Float = 1.0f
) {
    when (token.canonicalId) {
        "custom_slider" -> {
            val flexMod = if (token.sliderLengthMode == "flex" && token.sliderOrientation != "vertical") {
                Modifier.weight(1f, fill = true)
            } else {
                Modifier
            }
            StudioCustomSliderToken(
                token = token,
                state = state,
                config = LocalStudioLayoutConfig.current,
                modifier = flexMod
            )
        }
        "seek_bar" -> {
            val hasPill = StudioPillSizing.isTokenPillVisible(token, isGlass)
            val seekBarCustomPill = token.customPillSpec
            val customSpec = if (token.pillContainerMode == StudioPillContainerMode.CUSTOM && seekBarCustomPill != null) {
                seekBarCustomPill.toUiPillSpec()
            } else null
            val baseSpec = customSpec ?: LocalStudioLayoutConfig.current.resolveMasterPillSpec().toUiPillSpec()

            val effectiveSpec = baseSpec.copy(
                heightDp = null,
                widthDp = null,
                widthPercent = 1.0f,
                paddingHDp = if (hasPill) 12f else 0f,
                paddingVDp = if (hasPill) 2f else 0f
            )

            val effectiveSeekStyle = LocalStudioLayoutConfig.current.progressBarStyle ?: state.progressBarStyle
            val isCapsuleGroove = effectiveSeekStyle.equals("capsule_groove", ignoreCase = true)

            Box(
                modifier = Modifier
                    .weight(1f, fill = true)
                    .heightIn(min = 48.dp)
                    .onGloballyPositioned { coords ->
                        val rootH = coords.findRootCoordinates().size.height
                        val topY = coords.positionInRoot().y
                        val dist = (rootH - topY).toInt().coerceAtLeast(0)
                        if (dist > 0) {
                            state.bottomControlsHeightPx = dist
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                FreedomPill(
                    spec = effectiveSpec,
                    hasPill = hasPill && !isCapsuleGroove,
                    clipContent = false,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FreedomProgressBar(
                        progress = state.progress,
                        onTapSeek = { state.seekTo(it, exact = true) },
                        onSeek = { state.seekTo(it, exact = false) },
                        onSeekStarted = { state.onSeekStarted() },
                        onSeekEnded = { state.onSeekEnded(it) },
                        chapterBoundaries = if (state.enableChaptersInSeekbar) state.chapterBoundaryFractions else emptyList(),
                        bookmarkFractions = state.bookmarkFractions,
                        style = effectiveSeekStyle,
                        thicknessMode = LocalStudioLayoutConfig.current.progressBarThickness ?: state.progressBarThickness,
                        activeColor = FreedomPalette.resolveProgressBarColor(LocalStudioLayoutConfig.current.progressBarColorHex ?: state.progressBarColor, LocalFreedomColors.current.playerAccent),
                        pinStyle = LocalStudioLayoutConfig.current.progressBarPinStyle.takeIf { it.isNotBlank() } ?: state.progressBarPinStyle,
                        pinSizeMode = LocalStudioLayoutConfig.current.progressBarPinSize.takeIf { it.isNotBlank() } ?: state.progressBarPinSize,
                        pinExcitedSizeMode = LocalStudioLayoutConfig.current.progressBarPinExcitedSize.takeIf { it.isNotBlank() } ?: state.progressBarPinExcitedSize,
                        pinColorMode = LocalStudioLayoutConfig.current.progressBarPinColorHex.takeIf { it.isNotBlank() } ?: state.progressBarPinColor,
                        capsuleHousingStyle = LocalStudioLayoutConfig.current.progressBarCapsuleHousing.takeIf { it.isNotBlank() } ?: state.progressBarCapsuleHousing,
                        hasOuterPillHousing = hasPill,
                        outerPillSpec = if (hasPill && isCapsuleGroove) effectiveSpec else null,
                        themeAccentColor = LocalFreedomColors.current.playerAccent,
                        tapToSeek = state.tapToSeek,
                        enableFineScrubbing = state.enableFineScrubbing,
                        scrubbingEngine = state.scrubbingEngine,
                        mpvSeekPrecision = state.mpvSeekPrecision,
                        onFineScrubHaptic = { state.triggerSeekbarHaptic() },
                        barContainerHeight = if (hasPill) 42.dp else 48.dp,
                        thumbnailPreview = if (state.enableSeekbarThumbnailPreview && state.controlsVisible) { frac, thumbX, width ->
                            FloatingSeekbarThumbnailPreview(
                                videoPath = state.videoPath,
                                durationMs = state.durationMs,
                                scrubFraction = frac,
                                thumbXPx = thumbX,
                                containerWidthPx = width,
                                chapters = state.chapters
                            )
                        } else null,
                        onPullUpFilmstrip = if (state.enableSeekbarFilmstripGallery && state.controlsVisible) {
                            { state.openFilmstripGallery() }
                        } else null,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        else -> {
            val nonSeekbarAlpha = if (state.shouldFadeChromeForScrub) 0f else 1f
            if (token.type == StudioTokenType.SPACER && token.spacerMode == StudioSpacerMode.ELASTIC) {
                Spacer(Modifier.widthIn(min = token.minElasticWidthDp.dp).weight(1f, fill = false))
            } else {
                Box(modifier = Modifier.graphicsLayer { alpha = nonSeekbarAlpha }) {
                    StudioTokenRenderer(
                        token = token,
                        state = state,
                        isGlass = isGlass,
                        isMorphe = isMorphe,
                        onBack = onBack,
                        onSwitchToPortrait = onSwitchToPortrait,
                        totalWidthDp = totalWidthDp,
                        fixedSpacerScale = fixedSpacerScale
                    )
                }
            }
        }
    }
}


/**
 * Unified Token Renderer for Studio Mode 5.
 */
@Composable
internal fun StudioTokenRenderer(
    token: StudioToken,
    state: PlayerState,
    isGlass: Boolean,
    isMorphe: Boolean,
    onBack: () -> Unit,
    onSwitchToPortrait: () -> Unit,
    totalWidthDp: Float = 800f,
    fixedSpacerScale: Float = 1.0f
) {
    when (token.type) {
        StudioTokenType.SEPARATOR -> {
            val sepColor = when (token.separatorColorMode) {
                "accent" -> LocalFreedomColors.current.playerAccent
                "muted" -> Color(0xFF9E9E9E)
                else -> Color.White
            }.copy(alpha = token.separatorAlpha)
            Box(
                modifier = Modifier
                    .width(token.separatorWidthDp.dp)
                    .height(token.separatorHeightDp.dp)
                    .background(sepColor)
            )
        }
        StudioTokenType.SPACER -> {
            if (token.spacerMode == StudioSpacerMode.ELASTIC) {
                Spacer(Modifier.width(token.minElasticWidthDp.dp))
            } else {
                val resolvedW = (resolveSpacerWidthDp(token, totalWidthDp) * fixedSpacerScale).coerceAtLeast(2f)
                Spacer(Modifier.width(resolvedW.dp))
            }
        }
        StudioTokenType.STOPPER, StudioTokenType.RIGID_STOPPER -> {
            // Invisible in actual playback (Option 1)
            Spacer(Modifier.width(0.dp))
        }
        StudioTokenType.FURNITURE -> {
            when (token.canonicalId) {
                "video_title" -> {
                    val context = androidx.compose.ui.platform.LocalContext.current
                    val colors = LocalFreedomColors.current
                    val titleSizeSp = (token.fontSizeSp ?: 13.5f).sp
                    val titleWeight = when (token.fontWeightTier) {
                        "light" -> FontWeight.Light
                        "medium" -> FontWeight.Medium
                        "bold" -> FontWeight.Bold
                        else -> FontWeight.Normal
                    }
                    val titleFamily = if (token.isMonospace) androidx.compose.ui.text.font.FontFamily.Monospace else androidx.compose.ui.text.font.FontFamily.Default
                    val titleColor = when (token.fontColorMode) {
                        "accent" -> colors.playerAccent
                        "amber" -> Color(0xFFF59E0B)
                        "muted" -> Color(0xFF94A3B8)
                        "cyan" -> Color(0xFF06B6D4)
                        else -> Color.White
                    }
                    val titleLines = token.maxLines.coerceIn(1, 2)
                    val nudgeMod = if (token.horizontalOffsetDp != 0f) Modifier.offset(x = token.horizontalOffsetDp.dp) else Modifier

                    fun copyToClipboard(text: String) {
                        val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                        val clip = android.content.ClipData.newPlainText("FreedomPlayer", text)
                        clipboard?.setPrimaryClip(clip)
                    }

                    val onSingleTap: () -> Unit = {
                        when (token.tapActionId) {
                            "copy_title" -> {
                                copyToClipboard(state.videoTitle)
                                state.showToast("Copied title to clipboard")
                            }
                            "copy_path" -> {
                                copyToClipboard(state.videoPath ?: state.videoTitle)
                                state.showToast("Copied file path to clipboard")
                            }
                            "disabled" -> { /* No-op */ }
                            else -> { // "default", "open_media_info"
                                state.activeMenuPage = PlaybackMenuPage.MEDIA_INFO
                                state.threeDotMenuOpen = true
                            }
                        }
                    }

                    val onLongPress: (() -> Unit)? = when (token.longPressActionId) {
                        "copy_path" -> {
                            {
                                copyToClipboard(state.videoPath ?: state.videoTitle)
                                state.showToast("Copied file path to clipboard")
                            }
                        }
                        "open_media_info" -> {
                            {
                                state.activeMenuPage = PlaybackMenuPage.MEDIA_INFO
                                state.threeDotMenuOpen = true
                            }
                        }
                        "disabled" -> null
                        else -> { // "default", "copy_title"
                            {
                                copyToClipboard(state.videoTitle)
                                state.showToast("Copied title to clipboard")
                            }
                        }
                    }

                    val screenWidthDp = LocalConfiguration.current.screenWidthDp.toFloat().coerceAtLeast(320f)
                    val referenceWidthDp = if (totalWidthDp > 0f) totalWidthDp else screenWidthDp
                    val maxW = token.resolveMaxTextWidthDp(referenceWidthDp)
                    val maxTextMod = if (maxW != null && maxW > 0f) {
                        Modifier.widthIn(max = maxW.dp)
                    } else Modifier

                    val overflowStyle = token.textOverflowStyle.ifBlank { StudioTextOverflow.ELLIPSIS }
                    val textOverflow = when (overflowStyle) {
                        StudioTextOverflow.FADE, StudioTextOverflow.CLIP, StudioTextOverflow.MARQUEE -> TextOverflow.Clip
                        else -> TextOverflow.Ellipsis
                    }

                    val effectiveLines = if (overflowStyle == StudioTextOverflow.MARQUEE) 1 else titleLines

                    val textComposable: @Composable RowScope.() -> Unit = {
                        val textShadow = LocalPlayerTextShadow.current
                        var hasOverflow by remember(state.videoTitle, effectiveLines, maxW) { mutableStateOf(false) }

                        @OptIn(ExperimentalFoundationApi::class)
                        val overflowModifier = when (overflowStyle) {
                            StudioTextOverflow.FADE -> Modifier.edgeFade(token.alignment, 24.dp, enabled = { hasOverflow })
                            StudioTextOverflow.MARQUEE -> Modifier.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 1500)
                            else -> Modifier
                        }

                        BasicText(
                            state.videoTitle,
                            style = TextStyle(
                                color = if (token.fontColorMode.isNullOrBlank() || token.fontColorMode == "white") {
                                    com.freedom.player.core.ui.components.LocalFreedomPillContentColor.current
                                } else titleColor,
                                fontSize = titleSizeSp,
                                fontWeight = titleWeight,
                                fontFamily = titleFamily,
                                shadow = textShadow,
                                textAlign = when (token.alignment) {
                                    StudioAlignment.CENTER -> TextAlign.Center
                                    StudioAlignment.RIGHT -> TextAlign.End
                                    else -> TextAlign.Start
                                }
                            ),
                            maxLines = effectiveLines,
                            overflow = textOverflow,
                            onTextLayout = { hasOverflow = it.hasVisualOverflow },
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .then(overflowModifier)
                                .padding(horizontal = 4.dp)
                        )
                    }

                    val titleCustomPill = token.customPillSpec
                    val customSpec = if (token.pillContainerMode == StudioPillContainerMode.CUSTOM && titleCustomPill != null) {
                        titleCustomPill.toUiPillSpec()
                    } else null
                    val baseSpec = customSpec ?: LocalStudioLayoutConfig.current.resolveMasterPillSpec().toUiPillSpec()
                    val lockedHeightDp = if (effectiveLines == 1) baseSpec.heightDp else null
                    val effectiveSpec = baseSpec.copy(
                        paddingHDp = 10f,
                        paddingVDp = if (lockedHeightDp != null) 0f else 4f,
                        heightDp = lockedHeightDp
                    )
                    val hasPill = StudioPillSizing.isTokenPillVisible(token, isGlass)

                    FreedomPill(
                        spec = effectiveSpec,
                        hasPill = hasPill,
                        onClick = onSingleTap,
                        onLongClick = onLongPress,
                        modifier = Modifier
                            .then(nudgeMod)
                            .then(maxTextMod),
                        content = textComposable
                    )
                }
                "time_elapsed", "time_duration", "time_combined" -> {
                    val colors = LocalFreedomColors.current
                    var showCountdown by remember { mutableStateOf(false) }

                    val fontSize = token.fontSizeSp?.sp ?: when (token.size) {
                        StudioTokenSize.S -> 10.5.sp
                        StudioTokenSize.L -> 13.5.sp
                        StudioTokenSize.XL -> 15.sp
                        else -> 12.sp
                    }
                    val timeWeight = when (token.fontWeightTier) {
                        "light" -> FontWeight.Light
                        "normal" -> FontWeight.Normal
                        "bold" -> FontWeight.Bold
                        else -> FontWeight.Medium
                    }
                    val timeFamily = if (token.isMonospace) androidx.compose.ui.text.font.FontFamily.Monospace else androidx.compose.ui.text.font.FontFamily.Default
                    val timeColor = when (token.fontColorMode) {
                        "accent" -> colors.playerAccent
                        "amber" -> Color(0xFFF59E0B)
                        "muted" -> Color(0xFF94A3B8)
                        "cyan" -> Color(0xFF06B6D4)
                        else -> Color.White
                    }
                    val padH = when (token.size) {
                        StudioTokenSize.S -> 6.dp
                        StudioTokenSize.L -> 10.dp
                        StudioTokenSize.XL -> 12.dp
                        else -> 8.dp
                    }
                    val padV = when (token.size) {
                        StudioTokenSize.S -> 3.dp
                        StudioTokenSize.L -> 5.dp
                        StudioTokenSize.XL -> 7.dp
                        else -> 4.dp
                    }

                    val textStr = when (token.canonicalId) {
                        "time_elapsed" -> formatClockShort(state.positionMs)
                        "time_duration" -> if (showCountdown) "-${formatClockShort((state.durationMs - state.positionMs).coerceAtLeast(0L))}" else formatClockShort(state.durationMs)
                        else -> if (showCountdown) {
                            "${formatClockShort(state.positionMs)} / -${formatClockShort((state.durationMs - state.positionMs).coerceAtLeast(0L))}"
                        } else {
                            "${formatClockShort(state.positionMs)} / ${formatClockShort(state.durationMs)}"
                        }
                    }

                    val onSingleTap: () -> Unit = {
                        when (token.canonicalId) {
                            "time_combined" -> {
                                when (token.tapActionId) {
                                    "open_sleep" -> {
                                        state.activeMenuPage = PlaybackMenuPage.SLEEP_TIMER
                                        state.threeDotMenuOpen = true
                                    }
                                    "disabled" -> { /* No-op */ }
                                    else -> { // "default", "toggle_countdown"
                                        showCountdown = !showCountdown
                                    }
                                }
                            }
                            "time_duration" -> {
                                when (token.tapActionId) {
                                    "jump_end" -> state.seekTo((state.durationMs - 10_000L).coerceAtLeast(0L).toFloat())
                                    "disabled" -> { /* No-op */ }
                                    else -> showCountdown = !showCountdown
                                }
                            }
                            "time_elapsed" -> {
                                when (token.tapActionId) {
                                    "seek_back_10" -> {
                                        state.seekBy(-10_000)
                                        state.showToast("-10s")
                                    }
                                    "disabled" -> { /* No-op */ }
                                    else -> {
                                        state.seekTo(0f)
                                        state.showToast("Rewind to 0:00")
                                    }
                                }
                            }
                            else -> { /* No-op */ }
                        }
                    }

                    val onLongPress: (() -> Unit)? = when (token.canonicalId) {
                        "time_combined" -> {
                            when (token.longPressActionId) {
                                "toggle_countdown" -> { { showCountdown = !showCountdown } }
                                "disabled" -> null
                                else -> {
                                    {
                                        state.activeMenuPage = PlaybackMenuPage.SLEEP_TIMER
                                        state.threeDotMenuOpen = true
                                    }
                                }
                            }
                        }
                        "time_duration" -> {
                            when (token.longPressActionId) {
                                "open_chapters" -> {
                                    {
                                        state.activeMenuPage = PlaybackMenuPage.BOOKMARKS
                                        state.threeDotMenuOpen = true
                                    }
                                }
                                "disabled" -> null
                                else -> {
                                    {
                                        state.activeMenuPage = PlaybackMenuPage.SLEEP_TIMER
                                        state.threeDotMenuOpen = true
                                    }
                                }
                            }
                        }
                        "time_elapsed" -> {
                            when (token.longPressActionId) {
                                "open_chapters" -> {
                                    {
                                        state.activeMenuPage = PlaybackMenuPage.BOOKMARKS
                                        state.threeDotMenuOpen = true
                                    }
                                }
                                "disabled" -> null
                                else -> {
                                    {
                                        state.seekTo(0f)
                                        state.showToast("Rewind to 0:00")
                                    }
                                }
                            }
                        }
                        else -> null
                    }

                    val textContent: @Composable RowScope.() -> Unit = {
                        val textShadow = LocalPlayerTextShadow.current
                        BasicText(
                            textStr,
                            style = TextStyle(
                                color = if (token.fontColorMode.isNullOrBlank() || token.fontColorMode == "white") {
                                    com.freedom.player.core.ui.components.LocalFreedomPillContentColor.current
                                } else timeColor,
                                fontSize = fontSize,
                                fontWeight = timeWeight,
                                fontFamily = timeFamily,
                                shadow = textShadow
                            )
                        )
                    }

                    val timeCustomPill = token.customPillSpec
                    val customSpec = if (token.pillContainerMode == StudioPillContainerMode.CUSTOM && timeCustomPill != null) {
                        timeCustomPill.toUiPillSpec()
                    } else null
                    val baseSpec = customSpec ?: LocalStudioLayoutConfig.current.resolveMasterPillSpec().toUiPillSpec()
                    val effectiveSpec = baseSpec.copy(
                        paddingHDp = padH.value,
                        paddingVDp = if (baseSpec.heightDp != null) 0f else padV.value,
                        heightDp = baseSpec.heightDp
                    )
                    val hasPill = StudioPillSizing.isTokenPillVisible(token, isGlass)

                    FreedomPill(
                        spec = effectiveSpec,
                        hasPill = hasPill,
                        onClick = onSingleTap,
                        onLongClick = onLongPress,
                        content = textContent
                    )
                }
                "custom_slider" -> {
                    StudioCustomSliderToken(
                        token = token,
                        state = state,
                        config = LocalStudioLayoutConfig.current
                    )
                }
                "custom_stepper" -> {
                    StudioCustomStepperToken(
                        token = token,
                        state = state,
                        config = LocalStudioLayoutConfig.current
                    )
                }
                "seek_bar" -> {
                    // Fallback interactive seekbar scrubber if outside RowScope
                    val hasPill = StudioPillSizing.isTokenPillVisible(token, isGlass)
                    val seekBarCustomPill = token.customPillSpec
                    val customSpec = if (token.pillContainerMode == StudioPillContainerMode.CUSTOM && seekBarCustomPill != null) {
                        seekBarCustomPill.toUiPillSpec()
                    } else null
                    val baseSpec = customSpec ?: LocalStudioLayoutConfig.current.resolveMasterPillSpec().toUiPillSpec()

                    val effectiveSpec = baseSpec.copy(
                        heightDp = null,
                        widthDp = null,
                        widthPercent = 1.0f,
                        paddingHDp = if (hasPill) 12f else 0f,
                        paddingVDp = if (hasPill) 2f else 0f
                    )

                    val effectiveSeekStyle = LocalStudioLayoutConfig.current.progressBarStyle ?: state.progressBarStyle
                    val isCapsuleGroove = effectiveSeekStyle.equals("capsule_groove", ignoreCase = true)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .onGloballyPositioned { coords ->
                                val rootH = coords.findRootCoordinates().size.height
                                val topY = coords.positionInRoot().y
                                val dist = (rootH - topY).toInt().coerceAtLeast(0)
                                if (dist > 0) {
                                    state.bottomControlsHeightPx = dist
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        FreedomPill(
                            spec = effectiveSpec,
                            hasPill = hasPill && !isCapsuleGroove,
                            clipContent = false,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FreedomProgressBar(
                                progress = state.progress,
                                onTapSeek = { state.seekTo(it, exact = true) },
                                onSeek = { state.seekTo(it, exact = false) },
                                onSeekStarted = { state.onSeekStarted() },
                                onSeekEnded = { state.onSeekEnded(it) },
                                chapterBoundaries = if (state.enableChaptersInSeekbar) state.chapterBoundaryFractions else emptyList(),
                                bookmarkFractions = state.bookmarkFractions,
                                style = effectiveSeekStyle,
                                thicknessMode = LocalStudioLayoutConfig.current.progressBarThickness ?: state.progressBarThickness,
                                activeColor = FreedomPalette.resolveProgressBarColor(LocalStudioLayoutConfig.current.progressBarColorHex ?: state.progressBarColor, LocalFreedomColors.current.playerAccent),
                                pinStyle = LocalStudioLayoutConfig.current.progressBarPinStyle.takeIf { it.isNotBlank() } ?: state.progressBarPinStyle,
                                pinSizeMode = LocalStudioLayoutConfig.current.progressBarPinSize.takeIf { it.isNotBlank() } ?: state.progressBarPinSize,
                                pinExcitedSizeMode = LocalStudioLayoutConfig.current.progressBarPinExcitedSize.takeIf { it.isNotBlank() } ?: state.progressBarPinExcitedSize,
                                pinColorMode = LocalStudioLayoutConfig.current.progressBarPinColorHex.takeIf { it.isNotBlank() } ?: state.progressBarPinColor,
                                capsuleHousingStyle = LocalStudioLayoutConfig.current.progressBarCapsuleHousing.takeIf { it.isNotBlank() } ?: state.progressBarCapsuleHousing,
                                hasOuterPillHousing = hasPill,
                                outerPillSpec = if (hasPill && isCapsuleGroove) effectiveSpec else null,
                                themeAccentColor = LocalFreedomColors.current.playerAccent,
                                tapToSeek = state.tapToSeek,
                                enableFineScrubbing = state.enableFineScrubbing,
                                scrubbingEngine = state.scrubbingEngine,
                                mpvSeekPrecision = state.mpvSeekPrecision,
                                onFineScrubHaptic = { state.triggerSeekbarHaptic() },
                                barContainerHeight = if (hasPill) 42.dp else 48.dp,
                                thumbnailPreview = if (state.enableSeekbarThumbnailPreview && state.controlsVisible) { frac, thumbX, width ->
                                    FloatingSeekbarThumbnailPreview(
                                        videoPath = state.videoPath,
                                        durationMs = state.durationMs,
                                        scrubFraction = frac,
                                        thumbXPx = thumbX,
                                        containerWidthPx = width,
                                        chapters = state.chapters
                                    )
                                } else null,
                                onPullUpFilmstrip = if (state.enableSeekbarFilmstripGallery && state.controlsVisible) {
                                    { state.openFilmstripGallery() }
                                } else null,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                "chapter_pill" -> {
                    StudioChapterPill(token = token, state = state, isGlass = isGlass)
                }
            }
        }
        else -> {
            if (token.canonicalId == "island_container") {
                StudioIslandContainerRenderer(
                    token = token,
                    state = state,
                    isGlass = isGlass,
                    isMorphe = isMorphe,
                    onBack = onBack,
                    onSwitchToPortrait = onSwitchToPortrait
                )
            } else {
                // ACTION BUTTON
                RenderStudioActionButton(
                    token = token,
                    state = state,
                    isGlass = isGlass,
                    isMorphe = isMorphe,
                    onBack = onBack,
                    onSwitchToPortrait = onSwitchToPortrait
                )
            }
        }
    }
}

/**
 * Modular Island / Capsule Container Box (Dev120):
 * Encapsulates an ordered list of tools into a unified, frosted capsule.
 * Supports fine-tuned corner radius (0dp sharp squarish to 32dp full pill),
 * custom background opacity (1% increments), border stroke width, edge padding, and inner gap spacing.
 */
@Composable
internal fun StudioIslandContainerRenderer(
    token: StudioToken,
    state: PlayerState,
    isGlass: Boolean,
    isMorphe: Boolean,
    onBack: () -> Unit,
    onSwitchToPortrait: () -> Unit
) {
    val scaleFactor = LocalStudioScaleFactor.current
    val radiusDp = (token.resolveIslandCornerRadiusDp() * scaleFactor).dp
    val padH = (token.resolveIslandPaddingHDp() * scaleFactor).dp
    val padV = (token.resolveIslandPaddingVDp() * scaleFactor).dp
    val gap = (token.resolveIslandSpacingDp() * scaleFactor).dp
    val bgAlpha = token.resolveIslandBgAlpha()
    val borderAlpha = token.resolveIslandBorderAlpha()
    val borderWidth = (token.resolveIslandBorderWidthDp() * scaleFactor).dp

    val config = LocalStudioLayoutConfig.current
    val nudgeMod = if (token.horizontalOffsetDp != 0f) Modifier.offset(x = (token.horizontalOffsetDp * scaleFactor).dp) else Modifier
    val innerTokens = token.resolveInnerTokens()

    val islandRowContent: @Composable () -> Unit = {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(gap)
        ) {
            innerTokens.forEach { childToken ->
                when (childToken.canonicalId) {
                    "video_title" -> {
                        val title = state.videoTitle.ifEmpty { "Freedom Player" }
                        BasicText(
                            text = title,
                            style = TextStyle(
                                color = Color.White,
                                fontSize = (13 * scaleFactor).sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .padding(horizontal = (4 * scaleFactor).dp)
                        )
                    }
                    "time_elapsed", "time_duration", "time_combined" -> {
                        val timeText = when (childToken.canonicalId) {
                            "time_elapsed" -> formatClockShort(state.positionMs)
                            "time_duration" -> formatClockShort(state.durationMs)
                            else -> "${formatClockShort(state.positionMs)} / ${formatClockShort(state.durationMs)}"
                        }
                        BasicText(
                            text = timeText,
                            style = TextStyle(
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = (11 * scaleFactor).sp,
                                fontWeight = FontWeight.Medium
                            ),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = (2 * scaleFactor).dp)
                        )
                    }
                    "chapter_pill" -> {
                        StudioChapterPill(token = childToken, state = state, isGlass = isGlass)
                    }
                    "separator" -> {
                        Box(
                            modifier = Modifier
                                .width((1 * scaleFactor).dp.coerceAtLeast(1.dp))
                                .height((14 * scaleFactor).dp)
                                .background(Color.White.copy(alpha = 0.25f))
                        )
                    }
                    "spring_gap" -> {
                        Spacer(modifier = Modifier.width((8 * scaleFactor).dp))
                    }
                    else -> {
                        // Inherit size from capsule if childToken.size is default/unspecified
                        val resolvedChild = if (childToken.size.isEmpty() || childToken.size == StudioTokenSize.M) {
                            childToken.copy(size = token.size)
                        } else childToken
                        RenderStudioActionButton(
                            token = resolvedChild,
                            state = state,
                            isGlass = StudioPillSizing.isTokenPillVisible(resolvedChild, isGlass),
                            isMorphe = isMorphe,
                            onBack = onBack,
                            onSwitchToPortrait = onSwitchToPortrait
                        )
                    }
                }
            }
        }
    }

    if (token.islandThemeMode == "inherit") {
        val islandHasPill = StudioPillSizing.isTokenPillVisible(token, isGlass)
        val customSpec = if (token.pillContainerMode == StudioPillContainerMode.CUSTOM && token.customPillSpec != null) {
            token.customPillSpec?.toUiPillSpec()
        } else null
        val baseSpec = customSpec ?: config.resolveMasterPillSpec().toUiPillSpec()
        val effectiveSpec = baseSpec.copy(
            paddingHDp = padH.value,
            paddingVDp = padV.value,
            heightDp = null,
            widthDp = null
        )
        FreedomPill(
            spec = effectiveSpec,
            hasPill = islandHasPill,
            modifier = nudgeMod
        ) {
            islandRowContent()
        }
    } else {
        val c = if (token.customPillFillHex != null) {
            runCatching { Color(android.graphics.Color.parseColor(token.customPillFillHex)) }.getOrDefault(Color.Black)
        } else {
            Color.Black
        }
        val pillBg = c.copy(alpha = bgAlpha)
        val pillBorder = if (token.islandFrostedGlass) {
            Color.White.copy(alpha = (borderAlpha + 0.20f).coerceAtMost(0.9f))
        } else {
            Color.White.copy(alpha = borderAlpha)
        }
        val shape = RoundedCornerShape(radiusDp)

        Box(
            modifier = Modifier
                .then(nudgeMod)
                .clip(shape)
                .background(pillBg)
                .border(borderWidth, pillBorder, shape)
                .padding(horizontal = padH, vertical = padV),
            contentAlignment = Alignment.Center
        ) {
            islandRowContent()
        }
    }
}


val LocalStudioScaleFactor = compositionLocalOf { 1.0f }

/**
 * Sizing metrics for morphing tokens across S, M, L, XL tiers.
 */
internal data class TokenSizeSpecs(
    val buttonSize: Dp,
    val iconSize: Dp,
    val discSize: Dp,
    val stroke: Float
)


internal fun resolveTokenSizeSpecs(token: StudioToken, isHero: Boolean = false, scaleFactor: Float = 1.0f): TokenSizeSpecs {
    val baseIconDp = token.effectiveIconSizeDp(isHero)
    val opticalScale = StudioIconVariants.getOpticalMassScale(token)
    val scaledIconDp = (baseIconDp * scaleFactor * opticalScale).coerceAtLeast(10f)
    val baseDiscDp = baseIconDp + if (isHero) 20f else 14f
    val scaledDiscDp = (baseDiscDp * scaleFactor).coerceAtLeast(14f)
    val touchDp = if (token.hasPill) {
        scaledDiscDp
    } else {
        (baseIconDp + (if (isHero) 16f else 10f)) * scaleFactor
    }
    val strokeVal = (scaledIconDp * 0.10f).coerceIn(1.2f, 4.2f)
    return TokenSizeSpecs(
        buttonSize = touchDp.dp,
        iconSize = scaledIconDp.dp,
        discSize = scaledDiscDp.dp,
        stroke = strokeVal
    )
}


internal fun resolveTokenSizeSpecs(size: String, isHero: Boolean = false): TokenSizeSpecs {
    val token = StudioToken(id = "temp_token", size = size)
    return resolveTokenSizeSpecs(token, isHero)
}


/**
 * Responsive Chapter Pill & Bookmark badge supporting S, M, L, XL sizing tiers.
 */
@Composable
@OptIn(ExperimentalFoundationApi::class)
internal fun StudioChapterPill(
    token: StudioToken,
    state: PlayerState,
    isGlass: Boolean
) {
    val hasChapters = state.chapters.isNotEmpty()
    val hasBookmarks = state.bookmarks.isNotEmpty() || state.bookmarkFractions.isNotEmpty()
    if (!hasChapters && !hasBookmarks) return

    val onPillClick = {
        when (token.tapActionId) {
            "next_chapter" -> {
                val next = state.chapters.firstOrNull { it.timeMs > state.positionMs + 1000 }
                if (next != null) {
                    state.seekToTimestamp(next.timeMs, exact = true)
                    state.showToast("Chapter: ${next.title}")
                } else {
                    state.showToast(if (state.chapters.isEmpty()) "No chapters in this video" else "End of chapters")
                }
            }
            "open_bookmarks" -> {
                state.threeDotMenuOpen = false
                state.openPanel("bookmarks")
            }
            "disabled" -> { /* No-op */ }
            else -> { // "default", "toggle_panel"
                state.threeDotMenuOpen = false
                val targetTab = if (hasChapters) "chapters" else "bookmarks"
                state.togglePanel(targetTab)
            }
        }
    }

    val onPillLongClick: (() -> Unit)? = when (token.longPressActionId) {
        "prev_chapter" -> {
            {
                val prev = state.chapters.lastOrNull { it.timeMs < state.positionMs - 1500 }
                if (prev != null) {
                    state.seekToTimestamp(prev.timeMs, exact = true)
                    state.showToast("Chapter: ${prev.title}")
                } else {
                    state.seekToTimestamp(0L, exact = true)
                    state.showToast(if (state.chapters.isEmpty()) "No chapters in this video" else "Chapter: Start")
                }
            }
        }
        "toggle_panel" -> {
            {
                state.threeDotMenuOpen = false
                val targetTab = if (hasChapters) "chapters" else "bookmarks"
                state.togglePanel(targetTab)
            }
        }
        "disabled" -> null
        else -> { // "default", "next_chapter"
            {
                val next = state.chapters.firstOrNull { it.timeMs > state.positionMs + 1000 }
                if (next != null) {
                    state.seekToTimestamp(next.timeMs, exact = true)
                    state.showToast("Chapter: ${next.title}")
                } else {
                    state.showToast(if (state.chapters.isEmpty()) "No chapters in this video" else "End of chapters")
                }
            }
        }
    }

    val scaleFactor = LocalStudioScaleFactor.current
    val effectiveDp = token.effectiveIconSizeDp() * scaleFactor
    val chapterIconSize = (effectiveDp * 0.65f).dp
    val chapterFontSize = (effectiveDp * 0.52f).sp
    val config = LocalStudioLayoutConfig.current
    val effectiveHasPill = StudioPillSizing.isTokenPillVisible(token, isGlass)
    val nudgeMod = if (token.horizontalOffsetDp != 0f) Modifier.offset(x = token.horizontalOffsetDp.dp) else Modifier
    val screenWidthDp = LocalConfiguration.current.screenWidthDp.toFloat().coerceAtLeast(320f)
    val maxW = token.resolveMaxTextWidthDp(screenWidthDp)
    val maxTextMod = if (maxW != null && maxW > 0f) {
        Modifier.widthIn(max = maxW.dp)
    } else Modifier

    val chapterContent: @Composable RowScope.() -> Unit = {
        val textShadow = LocalPlayerTextShadow.current
        val iconShadow = LocalPlayerIconShadow.current
        if (hasChapters) {
            val chaptersDrawable = StudioIconVariants.resolveDrawable(token, config.iconSet, R.drawable.ic_m3_chapters)
            FloatingSilhouetteIcon(
                painter = painterResource(chaptersDrawable),
                contentDescription = null,
                tint = Color.White,
                shadowEnabled = !effectiveHasPill && iconShadow,
                modifier = Modifier.size(chapterIconSize)
            )
            val chapterOverflowStyle = token.textOverflowStyle.ifBlank { StudioTextOverflow.ELLIPSIS }
            val chapterTextOverflow = when (chapterOverflowStyle) {
                StudioTextOverflow.FADE, StudioTextOverflow.CLIP, StudioTextOverflow.MARQUEE -> TextOverflow.Clip
                else -> TextOverflow.Ellipsis
            }

            var hasChapterOverflow by remember(state.currentChapterTitle) { mutableStateOf(false) }

            @OptIn(ExperimentalFoundationApi::class)
            val chapterOverflowMod = when (chapterOverflowStyle) {
                StudioTextOverflow.FADE -> Modifier.edgeFade(StudioAlignment.LEFT, 20.dp, enabled = { hasChapterOverflow })
                StudioTextOverflow.MARQUEE -> Modifier.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 1500)
                else -> Modifier
            }

            BasicText(
                state.currentChapterTitle.ifBlank { "Chapter" },
                style = TextStyle(
                    color = com.freedom.player.core.ui.components.LocalFreedomPillContentColor.current,
                    fontSize = chapterFontSize,
                    fontWeight = if (token.size == StudioTokenSize.XL) FontWeight.Bold else FontWeight.Medium,
                    shadow = textShadow
                ),
                maxLines = 1,
                overflow = chapterTextOverflow,
                onTextLayout = { hasChapterOverflow = it.hasVisualOverflow },
                modifier = Modifier
                    .weight(1f, fill = false)
                    .then(chapterOverflowMod)
            )
        } else {
            val bookmarkDrawable = if (token.iconVariant != null && token.iconVariant != "default") {
                StudioIconVariants.resolveDrawable(token, config.iconSet, R.drawable.ic_m3_bookmark)
            } else {
                StudioIconVariants.resolveDrawable(
                    token.copy(id = "bookmark", baseId = "bookmark"),
                    config.iconSet,
                    R.drawable.ic_m3_bookmark
                )
            }
            Image(
                painter = painterResource(bookmarkDrawable),
                contentDescription = null,
                colorFilter = ColorFilter.tint(Color.White),
                modifier = Modifier.size(chapterIconSize)
            )
            val count = state.bookmarks.size.coerceAtLeast(state.bookmarkFractions.size)
            BasicText(
                if (count > 0) "Bookmarks ($count)" else "Bookmarks",
                style = TextStyle(
                    color = com.freedom.player.core.ui.components.LocalFreedomPillContentColor.current,
                    fontSize = chapterFontSize,
                    fontWeight = if (token.size == StudioTokenSize.XL) FontWeight.Bold else FontWeight.Medium,
                    shadow = textShadow
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
        }
    }

    val tokenCustomPill = token.customPillSpec
    val customSpec = if (token.pillContainerMode == StudioPillContainerMode.CUSTOM && tokenCustomPill != null) {
        tokenCustomPill.toUiPillSpec()
    } else null

    val baseSpec = customSpec ?: config.resolveMasterPillSpec().toUiPillSpec()
    val effectiveSpec = baseSpec.copy(
        paddingHDp = 8f,
        paddingVDp = if (baseSpec.heightDp != null) 0f else 3f,
        heightDp = baseSpec.heightDp
    )

    FreedomPill(
        spec = effectiveSpec,
        hasPill = effectiveHasPill,
        onClick = onPillClick,
        onLongClick = onPillLongClick,
        modifier = Modifier
            .then(nudgeMod)
            .then(maxTextMod),
        content = chapterContent
    )
}


internal fun resolveStudioPillColors(
    config: StudioLayoutConfig,
    token: StudioToken,
    active: Boolean,
    activeColor: Color = Color(0xFF90CAF9)
): Pair<Color, Color> {
    if (active) {
        // Active pill glows in subtle ice-blue frosted blur with matching border
        return Pair(Color(0xFF90CAF9).copy(alpha = 0.32f), Color(0xFF90CAF9).copy(alpha = 0.55f))
    }
    val customPill = token.customPillSpec
    val customSpec = if (token.pillContainerMode == StudioPillContainerMode.CUSTOM && customPill != null) {
        customPill.toUiPillSpec()
    } else null
    val baseSpec = customSpec ?: config.resolveMasterPillSpec().toUiPillSpec()
    val bg = baseSpec.fillColor.copy(alpha = baseSpec.bgTopAlpha)
    val border = baseSpec.borderColor.copy(alpha = baseSpec.borderTopAlpha)
    return Pair(bg, border)
}

