package com.freedom.player.feature.player

import android.app.Activity
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.ui.components.SuperButton
import com.freedom.player.core.data.*
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.R
import com.freedom.player.core.ui.settings.StudioIconVariants
import com.freedom.player.core.ui.components.*
import `is`.xyz.mpv.MPVLib


/**
 * Universal Action Disc providing consistent pill (glass background) styling
 * and morphing dimensions across all icon sets and size tiers.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun StudioActionDisc(
    token: StudioToken,
    isGlass: Boolean = token.hasPill,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    active: Boolean = false,
    isToggleable: Boolean = false,
    activeColor: Color? = null,
    solidActive: Boolean = false,
    contentAlpha: Float = 1.0f,
    suppressIconShadow: Boolean = false,
    content: @Composable (iconSize: Dp, iconTint: Color) -> Unit
) {
    val isHero = LocalStudioIsHero.current
    val scaleFactor = LocalStudioScaleFactor.current
    val specs = resolveTokenSizeSpecs(token, isHero, scaleFactor)
    val buttonHasPill = StudioPillSizing.isTokenPillVisible(token, isGlass)
    val nudgeMod = if (token.horizontalOffsetDp != 0f) Modifier.offset(x = token.horizontalOffsetDp.dp) else Modifier

    val studioConfig = LocalStudioLayoutConfig.current
    val customPillSpec = token.customPillSpec
    val customSpec = if (token.pillContainerMode == StudioPillContainerMode.CUSTOM && customPillSpec != null) {
        customPillSpec.toUiPillSpec()
    } else null
    val baseSpec = customSpec ?: studioConfig.resolveMasterPillSpec().toUiPillSpec()

    val themeAccent = activeColor ?: LocalFreedomColors.current.playerAccent
    // Respect privacy mode and operational availability: active indicators never light up if contentAlpha < 1.0f
    val isAvailable = contentAlpha >= 1.0f
    val visuals = StudioActiveStateResolver.resolveActiveVisuals(
        token = token,
        spec = baseSpec,
        hasPill = buttonHasPill,
        isActive = active,
        isToggleable = isToggleable,
        isAvailable = isAvailable,
        themeAccent = themeAccent,
        solidActive = solidActive
    )
    val effectiveTint = visuals.resolveContentTint(contentAlpha)

    if (buttonHasPill) {
        val marginDp = baseSpec.discMarginDp.coerceIn(2f, 16f)
        val discDp = (specs.iconSize.value + (2f * marginDp * scaleFactor)).coerceAtLeast(14f)
        val resolvedDiscShape = when (baseSpec.shape) {
            PillShape.SQUIRCLE -> PillShape.SQUIRCLE
            PillShape.ROUNDED_RECT -> PillShape.ROUNDED_RECT
            else -> PillShape.CIRCLE
        }
        val resolvedCornerRadiusDp = when (resolvedDiscShape) {
            PillShape.SQUIRCLE -> (discDp * 0.35f).coerceAtLeast(4f)
            PillShape.ROUNDED_RECT -> baseSpec.cornerRadiusDp.coerceIn(0f, discDp / 2f)
            else -> discDp / 2f
        }
        val effectiveSpec = baseSpec.copy(
            heightDp = discDp,
            widthDp = discDp,
            paddingHDp = 0f,
            paddingVDp = 0f,
            shape = resolvedDiscShape,
            cornerRadiusDp = resolvedCornerRadiusDp
        )

        Box(
            modifier = Modifier
                .then(nudgeMod)
                .requiredSize(specs.buttonSize.coerceAtLeast(discDp.dp)),
            contentAlignment = Alignment.Center
        ) {
            FreedomPill(
                spec = effectiveSpec,
                hasPill = true,
                isActive = visuals.isEffectiveActive,
                activeColor = visuals.pillActiveColor,
                glowEnabled = visuals.pillGlowEnabled,
                isInvertActive = visuals.isInvertActive,
                isHaloRingActive = visuals.isHaloRingActive,
                indicatorColor = visuals.indicatorColor,
                onClick = onClick,
                onLongClick = onLongClick
            ) {
                Box(
                    modifier = Modifier.size(discDp.dp),
                    contentAlignment = Alignment.Center
                ) {
                    content(specs.iconSize, effectiveTint)
                    StudioActiveOverlayIndicators(
                        visuals = visuals,
                        pillShape = resolvedDiscShape,
                        containerSizeDp = discDp,
                        scaleFactor = scaleFactor
                    )
                }
            }
        }
    } else {
        val clickModifier = if (onLongClick != null) {
            Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
        } else {
            Modifier.clickable(onClick = onClick)
        }

        Box(
            modifier = Modifier
                .then(nudgeMod)
                .requiredSize(specs.buttonSize)
                .clip(CircleShape)
                .then(clickModifier),
            contentAlignment = Alignment.Center
        ) {
            if (visuals.isInvertActive) {
                Box(
                    modifier = Modifier
                        .requiredSize(specs.buttonSize)
                        .clip(CircleShape)
                        .background(visuals.indicatorColor.copy(alpha = contentAlpha))
                        .border(if (visuals.isHaloRingActive) 1.5.dp else 0.75.dp, visuals.indicatorColor.copy(alpha = contentAlpha), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    content(specs.iconSize, effectiveTint)
                }
            } else {
                val invertBgModifier = if (visuals.isInvertActive) {
                    Modifier.background(visuals.indicatorColor, CircleShape)
                } else Modifier
                val haloModifier = if (visuals.isHaloRingActive) {
                    Modifier.border(1.5.dp, visuals.indicatorColor, CircleShape)
                } else Modifier

                Box(
                    modifier = Modifier
                        .requiredSize(specs.buttonSize)
                        .clip(CircleShape)
                        .then(invertBgModifier)
                        .then(haloModifier),
                    contentAlignment = Alignment.Center
                ) {
                    val hasIconShadow = !suppressIconShadow && LocalPlayerIconShadow.current && !visuals.isInvertActive
                    if (hasIconShadow) {
                        // Layer 1: Downward 1.2dp 70% black grounding silhouette underlay
                        Box(modifier = Modifier.offset(x = 0.dp, y = PlayerShadowTokens.IconShadowOffset)) {
                            content(specs.iconSize, Color.Black.copy(alpha = PlayerShadowTokens.IconShadowAlpha))
                        }
                    }
                    // Layer 2: Foreground crisp glyph
                    content(specs.iconSize, effectiveTint)
                    StudioActiveOverlayIndicators(
                        visuals = visuals,
                        pillShape = PillShape.CIRCLE,
                        containerSizeDp = specs.buttonSize.value,
                        scaleFactor = scaleFactor
                    )
                }
            }
        }
    }
}


/**
 * Action button dispatch supporting both Freedom icons and authentic YouTube/Morphe drawables.
 */
@Composable
internal fun RenderStudioActionButton(
    token: StudioToken,
    state: PlayerState,
    isGlass: Boolean,
    isMorphe: Boolean,
    onBack: () -> Unit,
    onSwitchToPortrait: () -> Unit
) {
    val context = LocalContext.current
    val studioConfig = LocalStudioLayoutConfig.current
    val iconSet = StudioIconSet.normalize(studioConfig.iconSet)
    val effectiveFamily = StudioIconVariants.resolveEffectiveIconFamily(token, iconSet)
    val isPhosphor = effectiveFamily == StudioIconSet.PHOSPHOR
    val useSharp = effectiveFamily == StudioIconSet.YOUTUBE_CINEMA || effectiveFamily == StudioIconSet.MORPHE_YT

    when (token.canonicalId) {
        "play_pause" -> {
            val isEffectivePlaying = if (token.isSimulatingActive) !state.isPlaying else state.isPlaying
            val (playRes, pauseRes) = StudioIconVariants.resolvePlayPauseDrawables(token, iconSet)

            val onSingleTap: () -> Unit = {
                when (token.tapActionId) {
                    "play_only" -> if (!state.isPlaying) state.play()
                    "pause_only" -> if (state.isPlaying) state.pause()
                    "disabled" -> { /* No-op */ }
                    else -> state.togglePlay()
                }
            }

            val onLongPress: (() -> Unit)? = when (token.longPressActionId) {
                "open_speed" -> {
                    {
                        state.activeMenuPage = PlaybackMenuPage.SPEED
                        state.threeDotMenuOpen = true
                    }
                }
                "toggle_repeat" -> {
                    {
                        state.cycleLoop()
                        state.showToast("Loop: ${state.loopState}")
                    }
                }
                "open_interface" -> {
                    {
                        state.activeMenuPage = PlaybackMenuPage.INTERFACE_ICONS
                        state.threeDotMenuOpen = true
                    }
                }
                "disabled" -> null
                else -> { // "default" -> rewind to 0:00
                    {
                        state.seekTo(0f, exact = true)
                        state.showToast("Rewound to 0:00")
                    }
                }
            }

            StudioActionDisc(
                token = token,
                isGlass = isGlass,
                onClick = onSingleTap,
                onLongClick = onLongPress
            ) { iconSize, tint ->
                Crossfade(
                    targetState = isEffectivePlaying,
                    animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                    label = "spring_play_pause_glyph"
                ) { playing ->
                    val drawableId = if (playing) pauseRes else playRes
                    Image(
                        painter = painterResource(drawableId),
                        contentDescription = if (playing) "Pause" else "Play",
                        colorFilter = ColorFilter.tint(tint),
                        modifier = Modifier.size(iconSize)
                    )
                }
            }
        }
        "back" -> {
            val onSingleTap: () -> Unit = {
                when (token.tapActionId) {
                    "disabled" -> { /* No-op */ }
                    else -> onBack()
                }
            }
            val onLongPress: (() -> Unit)? = when (token.longPressActionId) {
                "disabled" -> null
                else -> { { onBack() } }
            }
            StudioActionDisc(
                token = token,
                isGlass = isGlass,
                onClick = onSingleTap,
                onLongClick = onLongPress
            ) { iconSize, tint ->
                Image(
                    painter = painterResource(StudioIconVariants.resolveDrawable(token, iconSet, R.drawable.ic_m3_back)),
                    contentDescription = "Back",
                    colorFilter = ColorFilter.tint(tint),
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        "lock" -> {
            val isLockActive = state.isLocked || token.isSimulatingActive
            val contentAlpha = 1.0f

            val onSingleTap: () -> Unit = {
                when (token.tapActionId) {
                    "open_interface" -> {
                        state.activeMenuPage = PlaybackMenuPage.INTERFACE_ICONS
                        state.threeDotMenuOpen = true
                    }
                    "disabled" -> { /* No-op */ }
                    else -> { // "default" -> Lock All Controls
                        state.triggerHaptic()
                        state.isLocked = true
                        state.showToast("Controls Locked")
                    }
                }
            }

            val onLongPress: (() -> Unit)? = when (token.longPressActionId) {
                "lock_all" -> {
                    {
                        state.triggerHaptic()
                        state.isLocked = true
                        state.showToast("Controls Locked")
                    }
                }
                "disabled" -> null
                else -> { // "default" -> Open Interface Menu
                    {
                        state.activeMenuPage = PlaybackMenuPage.INTERFACE_ICONS
                        state.threeDotMenuOpen = true
                    }
                }
            }

            StudioActionDisc(
                token = token,
                isGlass = isGlass,
                active = isLockActive,
                isToggleable = true,
                contentAlpha = contentAlpha,
                onClick = onSingleTap,
                onLongClick = onLongPress
            ) { iconSize, tint ->
                val baseLockRes = StudioIconVariants.resolveDrawable(token, iconSet, R.drawable.ic_m3_lock)
                val lockRes = if (isLockActive && token.activeIndicatorStyle == StudioActiveIndicator.MORPH_FILL) {
                    StudioIconVariants.resolveStateDrawable(token, iconSet, isLocked = true)
                } else {
                    baseLockRes
                }
                Image(
                    painter = painterResource(lockRes),
                    contentDescription = "Lock",
                    colorFilter = ColorFilter.tint(tint),
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        "cast" -> {
            val isPrivacyActive by com.freedom.player.core.network.NetworkPrivacyGate.isPrivacyMode.collectAsState()
            val contentAlpha = if (isPrivacyActive) 0.38f else 1f
            val isCastActive = (state.isCasting || token.isSimulatingActive) && !isPrivacyActive

            val onSingleTap: () -> Unit = {
                if (isPrivacyActive) {
                    state.showToast("Casting is disabled while Privacy Mode is active.")
                } else {
                    when (token.tapActionId) {
                        "open_dialog" -> {
                            if (state.isCasting) {
                                state.showActiveCastDialog = true
                            } else {
                                state.showCastMenu = true
                            }
                        }
                        "toggle_cast" -> {
                            if (state.isCasting) {
                                state.showActiveCastDialog = true
                            } else {
                                state.showCastMenu = true
                            }
                        }
                        "disabled" -> { /* No-op */ }
                        else -> { // "default" -> Open Cast Side Panel
                            state.activeMenuPage = PlaybackMenuPage.CAST
                            state.threeDotMenuOpen = true
                        }
                    }
                }
            }

            val onLongPress: (() -> Unit)? = when (token.longPressActionId) {
                "open_dialog" -> {
                    {
                        if (isPrivacyActive) {
                            state.showToast("Casting is disabled while Privacy Mode is active.")
                        } else {
                            if (state.isCasting) {
                                state.showActiveCastDialog = true
                            } else {
                                state.showCastMenu = true
                            }
                        }
                    }
                }
                "disconnect" -> {
                    {
                        if (state.isCasting) {
                            state.showActiveCastDialog = true
                        } else {
                            state.showToast("No active casting session.")
                        }
                    }
                }
                "disabled" -> null
                else -> { // "default" -> Open Cast Side Panel
                    {
                        if (isPrivacyActive) {
                            state.showToast("Casting is disabled while Privacy Mode is active.")
                        } else {
                            state.activeMenuPage = PlaybackMenuPage.CAST
                            state.threeDotMenuOpen = true
                        }
                    }
                }
            }

            StudioActionDisc(
                token = token,
                isGlass = isGlass,
                active = isCastActive,
                isToggleable = true,
                contentAlpha = contentAlpha,
                onClick = onSingleTap,
                onLongClick = onLongPress
            ) { iconSize, tint ->
                val baseCastRes = StudioIconVariants.resolveDrawable(token, iconSet, R.drawable.ic_m3_cast)
                val castRes = if (isCastActive && token.activeIndicatorStyle == StudioActiveIndicator.MORPH_FILL) {
                    StudioIconVariants.resolveStateDrawable(token, iconSet, isCastConnected = true)
                } else {
                    baseCastRes
                }
                Image(
                    painter = painterResource(castRes),
                    contentDescription = "Cast",
                    colorFilter = ColorFilter.tint(tint),
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        "quality" -> {
            val ytSession = com.freedom.player.core.network.youtube.YouTubeSessionStore.getSession(state.videoPath)
            // Hide Quality token automatically on local/non-YouTube videos (shown in Studio edit/preview mode)
            if (ytSession == null && !token.isSimulatingActive) {
                return
            }
            val activeHeight = ytSession?.activeQuality?.height ?: 1080
            val badgeText = when (token.qualityDisplayMode) {
                "tier" -> when {
                    activeHeight >= 2160 -> "4K"
                    activeHeight >= 1440 -> "2K"
                    activeHeight >= 1080 -> "FHD"
                    activeHeight >= 720 -> "HD"
                    else -> "SD"
                }
                else -> if (activeHeight > 0) activeHeight.toString() else "Auto"
            }

            fun openQualityPicker() {
                state.activeMenuPage = PlaybackMenuPage.YOUTUBE_QUALITY
                state.threeDotMenuOpen = true
            }

            fun cycleQuality() {
                if (ytSession == null || ytSession.resolved.qualities.isEmpty()) return
                val nextIdx = (ytSession.activeQualityIndex + 1) % ytSession.resolved.qualities.size
                state.onSelectYouTubeQuality?.invoke(nextIdx)
            }

            fun resetTo360p() {
                if (ytSession == null || ytSession.resolved.qualities.isEmpty()) return
                val targetIdx = ytSession.resolved.qualities.indexOfFirst { it.height <= 360 }
                    .takeIf { it >= 0 } ?: (ytSession.resolved.qualities.size - 1)
                state.onSelectYouTubeQuality?.invoke(targetIdx)
            }

            val onSingleTap: () -> Unit = {
                if (ytSession != null) {
                    when (token.tapActionId) {
                        "cycle" -> cycleQuality()
                        "disabled" -> { /* No-op */ }
                        else -> openQualityPicker()
                    }
                }
            }

            val onLongPress: (() -> Unit)? = when (token.longPressActionId) {
                "disabled" -> null
                "cycle" -> { { if (ytSession != null) cycleQuality() } }
                "open_panel" -> { { if (ytSession != null) openQualityPicker() } }
                else -> { { if (ytSession != null) resetTo360p() } }
            }

            val resolvedHasPill = StudioPillSizing.isTokenPillVisible(token, isGlass)
            val studioConfig = LocalStudioLayoutConfig.current
            val customPillSpec = token.customPillSpec
            val activePillSpec = (if (token.pillContainerMode == StudioPillContainerMode.CUSTOM && customPillSpec != null) {
                customPillSpec.toUiPillSpec()
            } else {
                studioConfig.resolveMasterPillSpec().toUiPillSpec()
            })
            val isQualityActive = ((ytSession?.activeQuality?.height ?: 0) > 360)
            val resolvedVisuals = StudioActiveStateResolver.resolveActiveVisuals(
                token = token,
                spec = activePillSpec,
                hasPill = resolvedHasPill,
                isActive = isQualityActive,
                isToggleable = true,
                isAvailable = true,
                themeAccent = LocalFreedomColors.current.playerAccent
            )
            val textShadow = if (!resolvedHasPill && !resolvedVisuals.isInvertActive) LocalPlayerTextShadow.current else null
            val scaleFactor = LocalStudioScaleFactor.current
            val resolvedWeight = when (token.fontWeightTier) {
                "thin" -> FontWeight.Thin
                "light" -> FontWeight.Light
                "normal" -> FontWeight.Normal
                "medium" -> FontWeight.Medium
                "semibold" -> FontWeight.SemiBold
                "extrabold" -> FontWeight.ExtraBold
                else -> FontWeight.Bold
            }

            StudioActionDisc(
                token = token,
                isGlass = isGlass,
                onClick = onSingleTap,
                onLongClick = onLongPress,
                active = isQualityActive || token.isSimulatingActive,
                isToggleable = true,
                contentAlpha = 1.0f,
                suppressIconShadow = true
            ) { iconSize, iconTint ->
                val fontSize = ((token.fontSizeSp ?: (iconSize.value * 0.46f)) * scaleFactor)
                    .coerceIn(8f, 22f).sp
                BasicText(
                    text = badgeText,
                    style = TextStyle(
                        color = iconTint,
                        fontSize = fontSize,
                        fontWeight = resolvedWeight,
                        shadow = textShadow
                    ),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
        "hw_decoder" -> {
            val isDecoderActive = (state.effectiveDecoderBadge != "HW") || token.isSimulatingActive
            val contentAlpha = 1.0f

            val onSingleTap: () -> Unit = {
                when (token.tapActionId) {
                    "toggle_sw" -> {
                        val newMode = if (state.effectiveDecoderBadge == "SW") "HW" else "SW"
                        state.setDecoderMode(newMode)
                    }
                    "open_panel" -> {
                        state.activeMenuPage = PlaybackMenuPage.DECODER
                        state.threeDotMenuOpen = true
                    }
                    "disabled" -> { /* No-op */ }
                    else -> { // "default" -> Cycle Decoder (HW -> SW -> HW+)
                        state.cycleDecoderMode()
                    }
                }
            }

            val onLongPress: (() -> Unit)? = when (token.longPressActionId) {
                "reset_hw" -> {
                    {
                        state.setDecoderMode("HW")
                    }
                }
                "disabled" -> null
                else -> { // "default" -> Open Decoder Panel
                    {
                        state.activeMenuPage = PlaybackMenuPage.DECODER
                        state.threeDotMenuOpen = true
                    }
                }
            }

            StudioActionDisc(
                token = token,
                isGlass = isGlass,
                active = isDecoderActive,
                isToggleable = true,
                contentAlpha = contentAlpha,
                onClick = onSingleTap,
                onLongClick = onLongPress
            ) { iconSize, tint ->
                if (!token.iconVariant.isNullOrBlank() && token.iconVariant != "default") {
                    Image(
                        painter = painterResource(StudioIconVariants.resolveDrawable(token, iconSet)),
                        contentDescription = "Decoder",
                        colorFilter = ColorFilter.tint(tint),
                        modifier = Modifier.size(iconSize)
                    )
                } else {
                    val fontSize = (iconSize.value * 0.50f).coerceIn(8f, 22f).sp
                    BasicText(
                        state.effectiveDecoderBadge,
                        style = TextStyle(color = tint, fontSize = fontSize, fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
        "subtitles" -> {
            val subTracks = state.getSubtitleTracks()
            val hasSubs = subTracks.isNotEmpty() || !state.lastLoadedSubtitlePath.isNullOrEmpty()
            val isEnabled = (state.subtitlesEnabled && hasSubs) || token.isSimulatingActive

            val onSingleTap: () -> Unit = {
                when (token.tapActionId) {
                    "cycle" -> {
                        if (!hasSubs) {
                            state.showToast("No subtitle tracks available")
                        } else {
                            MPVLib.command(arrayOf("cycle", "sub"))
                            val activeTrack = state.getSubtitleTracks().firstOrNull { it.isSelected }
                            val trackName = activeTrack?.title?.ifBlank { null } ?: activeTrack?.lang?.ifBlank { null } ?: "Track ${activeTrack?.id}"
                            state.showToast(if (activeTrack != null) "Sub: $trackName" else "Subtitles cycled")
                        }
                    }
                    "open_sheet" -> {
                        state.activeMenuPage = PlaybackMenuPage.SUBTITLES
                        state.threeDotMenuOpen = true
                    }
                    "disabled" -> { /* No-op */ }
                    else -> { // "default" -> Toggle ON / OFF
                        if (!hasSubs) {
                            state.showToast("No subtitle tracks available")
                        } else {
                            state.subtitlesEnabled = !state.subtitlesEnabled
                            MPVLib.command(arrayOf("cycle", "sub"))
                            state.showToast(if (state.subtitlesEnabled) "Subtitles On" else "Subtitles Off")
                        }
                    }
                }
            }

            val onLongPress: (() -> Unit)? = when (token.longPressActionId) {
                "disabled" -> null
                else -> {
                    {
                        state.activeMenuPage = PlaybackMenuPage.SUBTITLES
                        state.threeDotMenuOpen = true
                    }
                }
            }

            StudioActionDisc(
                token = token,
                isGlass = isGlass,
                onClick = onSingleTap,
                onLongClick = onLongPress,
                active = isEnabled,
                isToggleable = true,
                solidActive = false
            ) { iconSize, tint ->
                val isSlashed = token.inactiveIconVariant == StudioInactiveIconVariant.SLASHED
                val baseSubRes = StudioIconVariants.resolveDrawable(token, iconSet, R.drawable.ic_m3_subtitles_outline)
                val subRes = if (isEnabled && token.activeIndicatorStyle == StudioActiveIndicator.MORPH_FILL) {
                    if (token.iconVariant == "script") R.drawable.ic_subtitle_track else StudioIconVariants.resolveStateDrawable(token, iconSet, isSubtitleActive = true)
                } else if (!isEnabled && isSlashed) {
                    if (isPhosphor) StudioIconVariants.getPhosphorDrawable("closed_captioning", token.iconWeight) else if (useSharp) R.drawable.ic_sharp_subtitles_off else R.drawable.ic_m3_subtitles_off
                } else {
                    baseSubRes
                }
                Image(
                    painter = painterResource(subRes),
                    contentDescription = if (isEnabled) "Subtitles On" else "Subtitles Off",
                    colorFilter = ColorFilter.tint(tint),
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        "playlist" -> {
            val isQueueOpen = state.isLandscapeSidebarOpen &&
                (state.activePanelTab == "playlist" || state.activePanelTab == "folder")
            val isActive = isQueueOpen || token.isSimulatingActive
            val iconRes = StudioIconVariants.resolveDrawable(
                token, iconSet,
                R.drawable.ic_phosphor_list_bullets_regular
            )
            StudioActionDisc(
                token = token,
                isGlass = isGlass,
                active = isActive,
                isToggleable = true,
                onClick = {
                    state.threeDotMenuOpen = false
                    state.quickHeaderPanelOpen = false
                    if (isQueueOpen) {
                        state.isLandscapeSidebarOpen = false
                    } else {
                        state.openPanel("playlist")
                    }
                }
            ) { iconSize, tint ->
                Image(
                    painter = painterResource(iconRes),
                    contentDescription = "Playlist & Folder",
                    colorFilter = ColorFilter.tint(tint),
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        "bookmark" -> {
            val hasBookmarks = state.bookmarks.isNotEmpty()
            val isBookmarkActive = hasBookmarks || token.isSimulatingActive
            val contentAlpha = 1.0f
            val indicatorStyle = token.activeIndicatorStyle

            val onSingleTap: () -> Unit = {
                when (token.tapActionId) {
                    "open_list" -> {
                        state.threeDotMenuOpen = false
                        state.quickHeaderPanelOpen = false
                        state.openPanel("bookmarks")
                    }
                    "open_panel" -> {
                        state.activeMenuPage = PlaybackMenuPage.BOOKMARKS
                        state.threeDotMenuOpen = true
                    }
                    "disabled" -> { /* No-op */ }
                    else -> { // "default", "open_add"
                        state.closePanels()
                        state.quickHeaderPanelOpen = false
                        state.pauseForOverlay()
                        state.activeMenuPage = PlaybackMenuPage.ADD_BOOKMARK
                        state.threeDotMenuOpen = true
                    }
                }
            }

            val onLongPress: (() -> Unit)? = when (token.longPressActionId) {
                "open_add" -> {
                    {
                        state.closePanels()
                        state.quickHeaderPanelOpen = false
                        state.pauseForOverlay()
                        state.activeMenuPage = PlaybackMenuPage.ADD_BOOKMARK
                        state.threeDotMenuOpen = true
                    }
                }
                "open_panel" -> {
                    {
                        state.activeMenuPage = PlaybackMenuPage.BOOKMARKS
                        state.threeDotMenuOpen = true
                    }
                }
                "disabled" -> null
                else -> { // "default", "open_list"
                    {
                        state.threeDotMenuOpen = false
                        state.quickHeaderPanelOpen = false
                        state.openPanel("bookmarks")
                    }
                }
            }

            StudioActionDisc(
                token = token,
                isGlass = isGlass,
                active = isBookmarkActive,
                isToggleable = true,
                contentAlpha = contentAlpha,
                onClick = onSingleTap,
                onLongClick = onLongPress
            ) { iconSize, tint ->
                val baseBookmarkRes = StudioIconVariants.resolveDrawable(token, iconSet, R.drawable.ic_m3_bookmark)
                val bookmarkRes = if (isBookmarkActive && indicatorStyle == StudioActiveIndicator.MORPH_FILL) {
                    StudioIconVariants.resolveStateDrawable(token, iconSet, isBookmarkSaved = true)
                } else {
                    baseBookmarkRes
                }

                Image(
                    painter = painterResource(bookmarkRes),
                    contentDescription = "Bookmark",
                    colorFilter = ColorFilter.tint(tint),
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        "overflow_menu" -> {
            val onSingleTap: () -> Unit = {
                when (token.tapActionId) {
                    "open_interface" -> {
                        state.panelOpen = false
                        state.activeMenuPage = PlaybackMenuPage.INTERFACE_ICONS
                        state.threeDotMenuOpen = true
                    }
                    "open_tools" -> {
                        state.panelOpen = false
                        state.activeMenuPage = PlaybackMenuPage.CAT_TOOLS_MORE
                        state.threeDotMenuOpen = true
                    }
                    "disabled" -> { /* No-op */ }
                    else -> { // "default", "toggle_menu"
                        state.panelOpen = false
                        state.activeMenuPage = PlaybackMenuPage.ROOT
                        state.threeDotMenuOpen = !state.threeDotMenuOpen
                    }
                }
            }

            val onLongPress: (() -> Unit)? = when (token.longPressActionId) {
                "toggle_menu" -> {
                    {
                        state.panelOpen = false
                        state.activeMenuPage = PlaybackMenuPage.ROOT
                        state.threeDotMenuOpen = !state.threeDotMenuOpen
                    }
                }
                "open_tools" -> {
                    {
                        state.panelOpen = false
                        state.activeMenuPage = PlaybackMenuPage.CAT_TOOLS_MORE
                        state.threeDotMenuOpen = true
                    }
                }
                "disabled" -> null
                else -> { // "default", "open_interface"
                    {
                        state.panelOpen = false
                        state.activeMenuPage = PlaybackMenuPage.INTERFACE_ICONS
                        state.threeDotMenuOpen = true
                    }
                }
            }

            StudioActionDisc(
                token = token,
                isGlass = isGlass,
                onClick = onSingleTap,
                onLongClick = onLongPress
            ) { iconSize, tint ->
                Image(
                    painter = painterResource(StudioIconVariants.resolveDrawable(token, iconSet, R.drawable.ic_m3_overflow)),
                    contentDescription = "Menu",
                    colorFilter = ColorFilter.tint(tint),
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        "prev" -> {
            val onSingleTap: () -> Unit = {
                when (token.tapActionId) {
                    "seek_start" -> {
                        state.seekTo(0f, exact = true)
                        state.showToast("Start of video")
                    }
                    "seek_back_10" -> {
                        state.seekBy(-10_000)
                        state.showToast("-10s")
                    }
                    "seek_back_30" -> {
                        state.seekBy(-30_000)
                        state.showToast("-30s")
                    }
                    "prev_folder" -> {
                        state.onPreviousFolderVideo?.invoke(state.positionMs, state.durationMs)
                    }
                    "disabled" -> { /* No-op */ }
                    else -> { // "default"
                        if (state.chapters.isNotEmpty()) {
                            val target = state.chapters.lastOrNull { it.timeMs < state.positionMs - 1500 }
                            if (target != null) {
                                state.positionMs = target.timeMs
                                MPVLib.command(arrayOf("seek", (target.timeMs / 1000.0).toString(), "absolute+exact"))
                                state.showToast("Chapter: ${target.title}")
                            } else {
                                state.onPreviousVideo?.invoke(state.positionMs, state.durationMs)
                            }
                        } else {
                            state.onPreviousVideo?.invoke(state.positionMs, state.durationMs)
                        }
                    }
                }
            }
            val onLongPress: (() -> Unit)? = when (token.longPressActionId) {
                "open_chapters" -> {
                    {
                        state.threeDotMenuOpen = false
                        state.openPanel("chapters")
                    }
                }
                "prev_video" -> {
                    {
                        state.onPreviousVideo?.invoke(state.positionMs, state.durationMs)
                        Unit
                    }
                }
                "prev_folder" -> {
                    {
                        state.onPreviousFolderVideo?.invoke(state.positionMs, state.durationMs)
                        Unit
                    }
                }
                "disabled" -> null
                else -> { // "default" -> rewind to 0:00
                    {
                        state.seekTo(0f, exact = true)
                        state.showToast("Start of video")
                    }
                }
            }
            StudioActionDisc(
                token = token,
                isGlass = isGlass,
                onClick = onSingleTap,
                onLongClick = onLongPress
            ) { iconSize, tint ->
                Image(
                    painter = painterResource(StudioIconVariants.resolveDrawable(token, iconSet, R.drawable.ic_m3_prev)),
                    contentDescription = "Previous",
                    colorFilter = ColorFilter.tint(tint),
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        "next" -> {
            val onSingleTap: () -> Unit = {
                when (token.tapActionId) {
                    "seek_fwd_10" -> {
                        state.seekBy(10_000)
                        state.showToast("+10s")
                    }
                    "seek_fwd_30" -> {
                        state.seekBy(30_000)
                        state.showToast("+30s")
                    }
                    "next_chapter" -> {
                        val target = state.chapters.firstOrNull { it.timeMs > state.positionMs + 1000 }
                        if (target != null) {
                            state.positionMs = target.timeMs
                            MPVLib.command(arrayOf("seek", (target.timeMs / 1000.0).toString(), "absolute+exact"))
                            state.showToast("Chapter: ${target.title}")
                        } else {
                            state.showToast("End of chapters")
                        }
                    }
                    "next_folder" -> {
                        state.onNextFolderVideo?.invoke(state.positionMs, state.durationMs)
                    }
                    "disabled" -> { /* No-op */ }
                    else -> { // "default"
                        if (state.chapters.isNotEmpty()) {
                            val target = state.chapters.firstOrNull { it.timeMs > state.positionMs + 1000 }
                            if (target != null) {
                                state.positionMs = target.timeMs
                                MPVLib.command(arrayOf("seek", (target.timeMs / 1000.0).toString(), "absolute+exact"))
                                state.showToast("Chapter: ${target.title}")
                            } else {
                                state.onNextVideo?.invoke(state.positionMs, state.durationMs)
                            }
                        } else {
                            state.onNextVideo?.invoke(state.positionMs, state.durationMs)
                        }
                    }
                }
            }
            val onLongPress: (() -> Unit)? = when (token.longPressActionId) {
                "open_chapters" -> {
                    {
                        state.threeDotMenuOpen = false
                        state.openPanel("chapters")
                    }
                }
                "next_folder" -> {
                    {
                        state.onNextFolderVideo?.invoke(state.positionMs, state.durationMs)
                        Unit
                    }
                }
                "disabled" -> null
                else -> { // "default" -> next video
                    {
                        state.onNextVideo?.invoke(state.positionMs, state.durationMs)
                        Unit
                    }
                }
            }
            StudioActionDisc(
                token = token,
                isGlass = isGlass,
                onClick = onSingleTap,
                onLongClick = onLongPress
            ) { iconSize, tint ->
                Image(
                    painter = painterResource(StudioIconVariants.resolveDrawable(token, iconSet, R.drawable.ic_m3_next)),
                    contentDescription = "Next",
                    colorFilter = ColorFilter.tint(tint),
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        "seek_back_10" -> {
            val onSingleTap: () -> Unit = {
                when (token.tapActionId) {
                    "seek_back_5" -> {
                        state.seekBy(-5_000)
                        state.showToast("-5s")
                    }
                    "seek_back_15" -> {
                        state.seekBy(-15_000)
                        state.showToast("-15s")
                    }
                    "seek_back_30" -> {
                        state.seekBy(-30_000)
                        state.showToast("-30s")
                    }
                    "disabled" -> { /* No-op */ }
                    else -> { // "default" -> -10s
                        state.seekBy(-10_000)
                        state.showToast("-10s")
                    }
                }
            }
            val onLongPress: (() -> Unit)? = when (token.longPressActionId) {
                "seek_start" -> {
                    {
                        state.seekTo(0f, exact = true)
                        state.showToast("Start of video")
                    }
                }
                "open_chapters" -> {
                    {
                        state.threeDotMenuOpen = false
                        state.openPanel("chapters")
                    }
                }
                "disabled" -> null
                else -> { // "default" -> -30s
                    {
                        state.seekBy(-30_000)
                        state.showToast("-30s")
                    }
                }
            }
            StudioActionDisc(
                token = token,
                isGlass = isGlass,
                onClick = onSingleTap,
                onLongClick = onLongPress
            ) { iconSize, tint ->
                Image(
                    painter = painterResource(StudioIconVariants.resolveDrawable(token, iconSet, R.drawable.ic_m3_seek_back_10)),
                    contentDescription = "-10s",
                    colorFilter = ColorFilter.tint(tint),
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        "seek_fwd_10" -> {
            val onSingleTap: () -> Unit = {
                when (token.tapActionId) {
                    "seek_fwd_5" -> {
                        state.seekBy(5_000)
                        state.showToast("+5s")
                    }
                    "seek_fwd_15" -> {
                        state.seekBy(15_000)
                        state.showToast("+15s")
                    }
                    "seek_fwd_30" -> {
                        state.seekBy(30_000)
                        state.showToast("+30s")
                    }
                    "disabled" -> { /* No-op */ }
                    else -> { // "default" -> +10s
                        state.seekBy(10_000)
                        state.showToast("+10s")
                    }
                }
            }
            val onLongPress: (() -> Unit)? = when (token.longPressActionId) {
                "jump_end" -> {
                    {
                        val target = (state.durationMs - 5000L).coerceAtLeast(0L)
                        state.seekToTimestamp(target, exact = true)
                        state.showToast("Jump to end")
                    }
                }
                "open_chapters" -> {
                    {
                        state.threeDotMenuOpen = false
                        state.openPanel("chapters")
                    }
                }
                "disabled" -> null
                else -> { // "default" -> +30s
                    {
                        state.seekBy(30_000)
                        state.showToast("+30s")
                    }
                }
            }
            StudioActionDisc(
                token = token,
                isGlass = isGlass,
                onClick = onSingleTap,
                onLongClick = onLongPress
            ) { iconSize, tint ->
                Image(
                    painter = painterResource(StudioIconVariants.resolveDrawable(token, iconSet, R.drawable.ic_m3_seek_fwd_10)),
                    contentDescription = "+10s",
                    colorFilter = ColorFilter.tint(tint),
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        "shuffle" -> {
            val isShuffleActive = state.isShuffleOn || token.isSimulatingActive
            val onSingleTap: () -> Unit = {
                when (token.tapActionId) {
                    "open_playback" -> {
                        state.activeMenuPage = PlaybackMenuPage.CAT_PLAYBACK
                        state.threeDotMenuOpen = true
                    }
                    "disabled" -> { /* No-op */ }
                    else -> { // "default"
                        state.toggleShuffle()
                        state.showToast(if (state.isShuffleOn) "Shuffle On" else "Shuffle Off")
                    }
                }
            }
            val onLongPress: (() -> Unit)? = when (token.longPressActionId) {
                "toggle_shuffle" -> {
                    {
                        state.toggleShuffle()
                        state.showToast(if (state.isShuffleOn) "Shuffle On" else "Shuffle Off")
                    }
                }
                "open_interface" -> {
                    {
                        state.activeMenuPage = PlaybackMenuPage.INTERFACE_ICONS
                        state.threeDotMenuOpen = true
                    }
                }
                "disabled" -> null
                else -> { // "default" -> open playback menu
                    {
                        state.activeMenuPage = PlaybackMenuPage.CAT_PLAYBACK
                        state.threeDotMenuOpen = true
                    }
                }
            }
            StudioActionDisc(
                token = token,
                isGlass = isGlass,
                active = isShuffleActive,
                isToggleable = true,
                onClick = onSingleTap,
                onLongClick = onLongPress
            ) { iconSize, tint ->
                Image(
                    painter = painterResource(StudioIconVariants.resolveDrawable(token, iconSet, R.drawable.ic_m3_shuffle)),
                    contentDescription = "Shuffle",
                    colorFilter = ColorFilter.tint(tint),
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        "aspect_ratio" -> {
            val isAspectActive = (state.aspectMode != AspectMode.FIT) || token.isSimulatingActive
            val contentAlpha = 1.0f

            fun cycleAspect() {
                val modes = AspectMode.entries
                val nextIdx = (modes.indexOf(state.aspectMode) + 1) % modes.size
                state.aspectMode = modes[nextIdx]
                state.showToast("Aspect: ${modes[nextIdx].label}")
            }

            val onSingleTap: () -> Unit = {
                when (token.tapActionId) {
                    "open_dialog" -> {
                        state.showAspectDialog = true
                    }
                    "open_panel" -> {
                        state.activeMenuPage = PlaybackMenuPage.ASPECT
                        state.threeDotMenuOpen = true
                    }
                    "toggle_zoom" -> {
                        state.aspectMode = if (state.aspectMode == AspectMode.FIT) AspectMode.CROP else AspectMode.FIT
                        state.showToast("Aspect: ${state.aspectMode.label}")
                    }
                    "disabled" -> { /* No-op */ }
                    else -> { // "default", "cycle" -> Cycle Aspect Ratio
                        cycleAspect()
                    }
                }
            }

            val onLongPress: (() -> Unit)? = when (token.longPressActionId) {
                "open_panel" -> {
                    {
                        state.activeMenuPage = PlaybackMenuPage.ASPECT
                        state.threeDotMenuOpen = true
                    }
                }
                "reset_fit" -> {
                    {
                        state.aspectMode = AspectMode.FIT
                        state.showToast("Aspect: Fit to screen")
                    }
                }
                "cycle" -> {
                    {
                        cycleAspect()
                    }
                }
                "disabled" -> null
                else -> { // "default", "open_dialog" -> Open Aspect Dialog
                    {
                        state.showAspectDialog = true
                    }
                }
            }

            StudioActionDisc(
                token = token,
                isGlass = isGlass,
                active = isAspectActive,
                isToggleable = true,
                contentAlpha = contentAlpha,
                onClick = onSingleTap,
                onLongClick = onLongPress
            ) { iconSize, tint ->
                Image(
                    painter = painterResource(StudioIconVariants.resolveDrawable(token, iconSet, R.drawable.ic_m3_aspect_ratio)),
                    contentDescription = "Aspect Ratio",
                    colorFilter = ColorFilter.tint(tint),
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        "rotate" -> {
            val onSingleTap: () -> Unit = {
                when (token.tapActionId) {
                    "open_menu" -> {
                        state.activeMenuPage = PlaybackMenuPage.VIDEO_ROTATION
                        state.threeDotMenuOpen = true
                    }
                    "disabled" -> { /* No-op */ }
                    else -> onSwitchToPortrait()
                }
            }
            val onLongPress: (() -> Unit)? = when (token.longPressActionId) {
                "toggle_orientation" -> {
                    { onSwitchToPortrait() }
                }
                "disabled" -> null
                else -> {
                    {
                        state.activeMenuPage = PlaybackMenuPage.VIDEO_ROTATION
                        state.threeDotMenuOpen = true
                    }
                }
            }
            StudioActionDisc(
                token = token,
                isGlass = isGlass,
                onClick = onSingleTap,
                onLongClick = onLongPress
            ) { iconSize, tint ->
                Image(
                    painter = painterResource(StudioIconVariants.resolveDrawable(token, iconSet, R.drawable.ic_m3_rotate)),
                    contentDescription = "Screen Orientation",
                    colorFilter = ColorFilter.tint(tint),
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        "loop" -> {
            val isLoopActive = (state.loopState != LoopState.OFF) || token.isSimulatingActive
            val contentAlpha = 1.0f

            fun cycleLoop() {
                state.cycleLoop()
                val label = when (state.loopState) {
                    LoopState.OFF -> "Off"
                    LoopState.PLAYLIST -> "All / Folder"
                    LoopState.SINGLE -> "Current Video"
                }
                state.showToast("Repeat: $label")
            }

            val onSingleTap: () -> Unit = {
                when (token.tapActionId) {
                    "toggle_single" -> {
                        state.loopState = if (state.loopState == LoopState.SINGLE) LoopState.OFF else LoopState.SINGLE
                        MPVLib.setPropertyString("loop-file", if (state.loopState == LoopState.SINGLE) "inf" else "no")
                        state.showToast(if (state.loopState == LoopState.SINGLE) "Repeat: Current Video" else "Repeat: Off")
                    }
                    "toggle_all" -> {
                        state.loopState = if (state.loopState == LoopState.PLAYLIST) LoopState.OFF else LoopState.PLAYLIST
                        MPVLib.setPropertyString("loop-file", "no")
                        state.showToast(if (state.loopState == LoopState.PLAYLIST) "Repeat: All / Folder" else "Repeat: Off")
                    }
                    "open_panel" -> {
                        state.activeMenuPage = PlaybackMenuPage.REPEAT
                        state.threeDotMenuOpen = true
                    }
                    "disabled" -> { /* No-op */ }
                    else -> { // "default", "cycle"
                        cycleLoop()
                    }
                }
            }

            val onLongPress: (() -> Unit)? = when (token.longPressActionId) {
                "reset_off" -> {
                    {
                        state.loopState = LoopState.OFF
                        MPVLib.setPropertyString("loop-file", "no")
                        state.showToast("Repeat: Off")
                    }
                }
                "toggle_single" -> {
                    {
                        state.loopState = if (state.loopState == LoopState.SINGLE) LoopState.OFF else LoopState.SINGLE
                        MPVLib.setPropertyString("loop-file", if (state.loopState == LoopState.SINGLE) "inf" else "no")
                        state.showToast(if (state.loopState == LoopState.SINGLE) "Repeat: Current Video" else "Repeat: Off")
                    }
                }
                "cycle" -> {
                    {
                        cycleLoop()
                    }
                }
                "disabled" -> null
                else -> { // "default", "open_panel"
                    {
                        state.activeMenuPage = PlaybackMenuPage.REPEAT
                        state.threeDotMenuOpen = true
                    }
                }
            }

            StudioActionDisc(
                token = token,
                isGlass = isGlass,
                active = isLoopActive,
                isToggleable = true,
                contentAlpha = contentAlpha,
                onClick = onSingleTap,
                onLongClick = onLongPress
            ) { iconSize, tint ->
                val loopRes = StudioIconVariants.resolveStateDrawable(
                    token = token,
                    iconSet = iconSet,
                    loopState = if (state.loopState == LoopState.SINGLE) "one" else if (state.loopState == LoopState.PLAYLIST) "all" else "off"
                )
                Image(
                    painter = painterResource(loopRes),
                    contentDescription = "Loop",
                    colorFilter = ColorFilter.tint(tint),
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        "speed" -> {
            val speedActive = (state.playbackSpeed != 1f) || token.isSimulatingActive
            val contentAlpha = 1.0f

            val onSingleTap: () -> Unit = {
                when (token.tapActionId) {
                    "toggle_2x" -> {
                        val newSpeed = if (state.playbackSpeed == 2.0f) 1.0f else 2.0f
                        state.playbackSpeed = newSpeed
                        MPVLib.setPropertyDouble("speed", newSpeed.toDouble())
                        val formatted = if (newSpeed % 1f == 0f) "${newSpeed.toInt()}x" else "${newSpeed}x"
                        state.showToast("Speed: $formatted")
                    }
                    "open_panel" -> {
                        state.activeMenuPage = PlaybackMenuPage.SPEED
                        state.threeDotMenuOpen = true
                    }
                    "reset" -> {
                        state.playbackSpeed = 1.0f
                        MPVLib.setPropertyDouble("speed", 1.0)
                        state.showToast("Speed: 1x")
                    }
                    "disabled" -> { /* No-op */ }
                    else -> { // "default" -> Cycle Speed
                        state.cycleSpeed()
                        val formatted = if (state.playbackSpeed % 1f == 0f) "${state.playbackSpeed.toInt()}x" else "${state.playbackSpeed}x"
                        state.showToast("Speed: $formatted")
                    }
                }
            }

            val onLongPress: (() -> Unit)? = when (token.longPressActionId) {
                "reset" -> {
                    {
                        state.playbackSpeed = 1.0f
                        MPVLib.setPropertyDouble("speed", 1.0)
                        state.showToast("Speed: 1x")
                    }
                }
                "disabled" -> null
                else -> { // "default" -> Open Speed Side Panel
                    {
                        state.activeMenuPage = PlaybackMenuPage.SPEED
                        state.threeDotMenuOpen = true
                    }
                }
            }

            StudioActionDisc(
                token = token,
                isGlass = isGlass,
                active = speedActive,
                isToggleable = true,
                contentAlpha = contentAlpha,
                onClick = onSingleTap,
                onLongClick = onLongPress
            ) { iconSize, tint ->
                if (!token.iconVariant.isNullOrBlank() && token.iconVariant != "default") {
                    Image(
                        painter = painterResource(StudioIconVariants.resolveDrawable(token, iconSet)),
                        contentDescription = "Playback Speed",
                        colorFilter = ColorFilter.tint(tint),
                        modifier = Modifier.size(iconSize)
                    )
                } else {
                    val speedVal = state.playbackSpeed
                    val speedText = if (speedVal % 1f == 0f) "${speedVal.toInt()}x" else "${speedVal}x"
                    val clampedFontSize = (iconSize.value * 0.45f).coerceIn(8.5f, 18f).sp
                    BasicText(
                        speedText,
                        style = TextStyle(color = tint, fontSize = clampedFontSize, fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
        "mute" -> {
            val isMuted = state.isMuted || token.isSimulatingActive
            val isSlashed = token.inactiveIconVariant == StudioInactiveIconVariant.SLASHED
            val baseMuteRes = StudioIconVariants.resolveDrawable(token, iconSet, R.drawable.ic_m3_mute)
            val muteDrawable = if (isSlashed && !isMuted) {
                baseMuteRes
            } else {
                StudioIconVariants.resolveStateDrawable(token, iconSet, isMuted = isMuted)
            }

            val onSingleTap: () -> Unit = {
                when (token.tapActionId) {
                    "open_tracks" -> {
                        state.activeMenuPage = PlaybackMenuPage.AUDIO_TRACKS
                        state.threeDotMenuOpen = true
                    }
                    "open_eq" -> {
                        state.activeMenuPage = PlaybackMenuPage.AUDIO_EQUALIZER
                        state.threeDotMenuOpen = true
                    }
                    "disabled" -> { /* No-op */ }
                    else -> { // "default" -> Toggle Mute
                        state.toggleMute()
                        state.showToast(if (state.isMuted) "Muted" else "Unmuted")
                    }
                }
            }

            val onLongPress: (() -> Unit)? = when (token.longPressActionId) {
                "open_eq" -> {
                    {
                        state.activeMenuPage = PlaybackMenuPage.AUDIO_EQUALIZER
                        state.threeDotMenuOpen = true
                    }
                }
                "reset_volume" -> {
                    {
                        state.isMuted = false
                        MPVLib.setPropertyBoolean("mute", false)
                        MPVLib.setPropertyDouble("volume", 100.0)
                        state.showToast("Volume: 100%")
                    }
                }
                "disabled" -> null
                else -> { // "default" -> Open Audio Tracks
                    {
                        state.activeMenuPage = PlaybackMenuPage.AUDIO_TRACKS
                        state.threeDotMenuOpen = true
                    }
                }
            }

            StudioActionDisc(
                token = token,
                isGlass = isGlass,
                onClick = onSingleTap,
                onLongClick = onLongPress,
                active = isMuted,
                isToggleable = true,
                solidActive = false
            ) { iconSize, tint ->
                Image(
                    painter = painterResource(muteDrawable),
                    contentDescription = if (isMuted) "Unmute" else "Mute",
                    colorFilter = ColorFilter.tint(tint),
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        "pip" -> {
            val activity = context as? Activity
            val onSingleTap: () -> Unit = {
                when (token.tapActionId) {
                    "open_menu" -> {
                        state.activeMenuPage = PlaybackMenuPage.CAT_AUDIO_SUBTITLES
                        state.threeDotMenuOpen = true
                    }
                    "disabled" -> { /* No-op */ }
                    else -> { // "default", "enter_pip"
                        PipHelper.enterPip(activity, state.isPlaying, state.videoAspectRatio)
                    }
                }
            }

            val onLongPress: (() -> Unit)? = when (token.longPressActionId) {
                "enter_pip" -> {
                    {
                        PipHelper.enterPip(activity, state.isPlaying, state.videoAspectRatio)
                    }
                }
                "disabled" -> null
                else -> { // "default", "open_menu"
                    {
                        state.activeMenuPage = PlaybackMenuPage.CAT_AUDIO_SUBTITLES
                        state.threeDotMenuOpen = true
                    }
                }
            }

            StudioActionDisc(
                token = token,
                isGlass = isGlass,
                onClick = onSingleTap,
                onLongClick = onLongPress
            ) { iconSize, tint ->
                Image(
                    painter = painterResource(StudioIconVariants.resolveDrawable(token, iconSet, R.drawable.ic_m3_pip)),
                    contentDescription = "PiP",
                    colorFilter = ColorFilter.tint(tint),
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        "audio_track" -> {
            val ytSession = com.freedom.player.core.network.youtube.YouTubeSessionStore.getSession(state.videoPath)
            val ytAudioCount = ytSession?.resolved?.audioTracks?.size ?: 0
            val audioTracks = state.getAudioTracks()
            val hasMultipleAudio = ytAudioCount > 1 || audioTracks.size > 1
            val isAudioActive = hasMultipleAudio || token.isSimulatingActive
            val contentAlpha = 1.0f

            fun cycleAudio() {
                if (ytSession != null && ytAudioCount > 1) {
                    val nextIdx = (ytSession.activeAudioTrackIndex + 1) % ytAudioCount
                    state.onSelectYouTubeAudioTrack?.invoke(nextIdx)
                } else if (audioTracks.size > 1) {
                    MPVLib.command(arrayOf("cycle", "aid"))
                    val updated = state.getAudioTracks().firstOrNull { it.isSelected }
                    val label = updated?.title?.takeIf { it.isNotBlank() } ?: updated?.lang ?: "Track switched"
                    state.showToast("Audio: $label")
                } else {
                    state.activeMenuPage = PlaybackMenuPage.AUDIO_TRACKS
                    state.threeDotMenuOpen = true
                }
            }

            val onSingleTap: () -> Unit = {
                when (token.tapActionId) {
                    "cycle" -> cycleAudio()
                    "open_eq" -> {
                        state.activeMenuPage = PlaybackMenuPage.AUDIO_EQUALIZER
                        state.threeDotMenuOpen = true
                    }
                    "disabled" -> { /* No-op */ }
                    else -> { // "default", "open_panel"
                        state.activeMenuPage = PlaybackMenuPage.AUDIO_TRACKS
                        state.threeDotMenuOpen = true
                    }
                }
            }

            val onLongPress: (() -> Unit)? = when (token.longPressActionId) {
                "open_panel" -> {
                    {
                        state.activeMenuPage = PlaybackMenuPage.AUDIO_TRACKS
                        state.threeDotMenuOpen = true
                    }
                }
                "open_eq" -> {
                    {
                        state.activeMenuPage = PlaybackMenuPage.AUDIO_EQUALIZER
                        state.threeDotMenuOpen = true
                    }
                }
                "disabled" -> null
                else -> { // "default", "cycle"
                    {
                        cycleAudio()
                    }
                }
            }

            StudioActionDisc(
                token = token,
                isGlass = isGlass,
                active = isAudioActive,
                isToggleable = true,
                contentAlpha = contentAlpha,
                onClick = onSingleTap,
                onLongClick = onLongPress
            ) { iconSize, tint ->
                Image(
                    painter = painterResource(StudioIconVariants.resolveDrawable(token, iconSet, R.drawable.ic_m3_audio_track)),
                    contentDescription = "Audio Track",
                    colorFilter = ColorFilter.tint(tint),
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        "chapters" -> {
            val hasChapters = state.chapters.isNotEmpty() || token.isSimulatingActive
            val contentAlpha = 1.0f

            val onSingleTap: () -> Unit = {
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
                        val targetTab = if (state.chapters.isNotEmpty()) "chapters" else "bookmarks"
                        state.togglePanel(targetTab)
                    }
                }
            }

            val onLongPress: (() -> Unit)? = when (token.longPressActionId) {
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
                        val targetTab = if (state.chapters.isNotEmpty()) "chapters" else "bookmarks"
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

            StudioActionDisc(
                token = token,
                isGlass = isGlass,
                active = hasChapters,
                isToggleable = true,
                contentAlpha = contentAlpha,
                onClick = onSingleTap,
                onLongClick = onLongPress
            ) { iconSize, tint ->
                Image(
                    painter = painterResource(StudioIconVariants.resolveDrawable(token, iconSet, R.drawable.ic_m3_chapters)),
                    contentDescription = "Chapters",
                    colorFilter = ColorFilter.tint(tint),
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        "chapter_pill" -> {
            StudioChapterPill(token = token, state = state, isGlass = isGlass)
        }
        "super_button" -> {
            val (pillBg, pillBorder) = resolveStudioPillColors(
                config = LocalStudioLayoutConfig.current,
                token = token,
                active = false
            )
            val nudgeMod = if (token.horizontalOffsetDp != 0f) Modifier.offset(x = token.horizontalOffsetDp.dp) else Modifier

            val onSingleTap: () -> Unit = {
                when (token.tapActionId) {
                    "cycle_speed" -> {
                        state.cycleSpeed()
                        state.showToast("Speed: ${state.playbackSpeed}x")
                    }
                    "toggle_flip" -> {
                        state.toggleHorizontalFlip()
                        state.showToast(if (state.isFlippedHorizontally) "Mirror: Flipped" else "Mirror: Normal")
                    }
                    "open_aspect" -> {
                        state.showAspectDialog = true
                    }
                    "disabled" -> { /* No-op */ }
                    else -> { // "default", "cycle_aspect"
                        val modes = AspectMode.entries
                        val nextIdx = (modes.indexOf(state.aspectMode) + 1) % modes.size
                        state.aspectMode = modes[nextIdx]
                        state.showToast("Aspect: ${modes[nextIdx].label}")
                    }
                }
            }

            val onLongPressAction: () -> Unit = {
                when (token.longPressActionId) {
                    "open_aspect" -> {
                        state.showAspectDialog = true
                    }
                    "open_speed" -> {
                        state.activeMenuPage = PlaybackMenuPage.SPEED
                        state.threeDotMenuOpen = true
                    }
                    "toggle_orientation" -> {
                        onSwitchToPortrait()
                    }
                    "disabled" -> { /* No-op */ }
                    else -> { // "default", "reset_aspect"
                        state.aspectMode = AspectMode.FIT
                        state.showToast("Aspect: Reset to Fit")
                    }
                }
            }

            val swipeUpAction: () -> Unit = when (token.swipeUpActionId) {
                "open_menu" -> {
                    {
                        state.activeMenuPage = PlaybackMenuPage.ROOT
                        state.threeDotMenuOpen = true
                    }
                }
                "open_aspect" -> {
                    {
                        state.showAspectDialog = true
                    }
                }
                "open_speed" -> {
                    {
                        state.activeMenuPage = PlaybackMenuPage.SPEED
                        state.threeDotMenuOpen = true
                    }
                }
                "disabled" -> { {} }
                else -> onSwitchToPortrait // "default"
            }

            val swipeDownAction: () -> Unit = when (token.swipeDownActionId) {
                "back" -> onBack
                "toggle_mute" -> {
                    {
                        state.isMuted = !state.isMuted
                        val targetVol = if (state.isMuted) 0 else 100
                        MPVLib.setPropertyInt("volume", targetVol)
                        state.showToast(if (state.isMuted) "Muted" else "Unmuted")
                    }
                }
                "open_equalizer" -> {
                    {
                        state.activeMenuPage = PlaybackMenuPage.AUDIO_EQUALIZER
                        state.threeDotMenuOpen = true
                    }
                }
                "lock" -> {
                    {
                        state.isLocked = true
                    }
                }
                "disabled" -> { {} }
                else -> { // "default" = PiP
                    {
                        PipHelper.enterPip(context as? Activity, state.isPlaying, state.videoAspectRatio)
                    }
                }
            }

            val onCustomSwipeHorizontal: (String, Float) -> Unit = { actionId, offsetPx ->
                when (actionId) {
                    "seek" -> {
                        val seekSec = (offsetPx / 15f).toInt()
                        if (seekSec != 0) {
                            val newPos = (state.positionMs + seekSec * 1000L).coerceIn(0L, state.durationMs)
                            state.positionMs = newPos
                            MPVLib.command(arrayOf("seek", (newPos / 1000.0).toString(), "absolute"))
                            state.showToast("${if (seekSec > 0) "+" else ""}${seekSec}s")
                        }
                    }
                    "volume" -> {
                        val deltaVol = (offsetPx / 10f).toInt()
                        val currentVol: Int = runCatching { MPVLib.getPropertyInt("volume") }.getOrNull() ?: 100
                        val newVol = (currentVol + deltaVol).coerceIn(0, 100)
                        MPVLib.setPropertyInt("volume", newVol)
                        state.showToast("Volume: $newVol%")
                    }
                }
            }

            val superButtonHasPill = StudioPillSizing.isTokenPillVisible(token, isGlass)
            val superCustomSpec = if (token.pillContainerMode == StudioPillContainerMode.CUSTOM && token.customPillSpec != null) {
                token.customPillSpec?.toUiPillSpec()
            } else null
            val superBaseSpec = superCustomSpec ?: studioConfig.resolveMasterPillSpec().toUiPillSpec()

            Box(modifier = nudgeMod) {
                SuperButton(
                    currentSpeed = state.playbackSpeed,
                    isGlass = superButtonHasPill,
                    sizeTier = token.size,
                    customSizeDp = token.sizeDp,
                    iconVariant = token.iconVariant,
                    iconWeight = token.iconWeight,
                    iconScalePercent = token.iconScalePercent,
                    iconSet = iconSet,
                    pillSpec = superBaseSpec,
                    pillBg = pillBg,
                    pillBorder = pillBorder,
                    pullDirectionLeftward = true,
                    horizontalActionId = token.swipeHorizontalActionId ?: "default",
                    swipeUpActionId = token.swipeUpActionId ?: "default",
                    swipeDownActionId = token.swipeDownActionId ?: "default",
                    onCycleAspect = onSingleTap,
                    onResetAspect = onLongPressAction,
                    onSelectSpeed = { newSpeed ->
                        state.playbackSpeed = newSpeed
                        MPVLib.setPropertyDouble("speed", newSpeed.toDouble())
                        state.showToast("Speed: ${newSpeed}x")
                    },
                    onSwipeHorizontalCustom = onCustomSwipeHorizontal,
                    onSwipeUp = swipeUpAction,
                    onSwipeDown = swipeDownAction,
                    onInteraction = { state.userInteractionToken++ }
                )
            }
        }
        "screenshot" -> {
            val onSingleTap: () -> Unit = {
                when (token.tapActionId) {
                    "capture_clean" -> {
                        MPVLib.command(arrayOf("screenshot", "video"))
                        state.showToast("Clean frame captured")
                    }
                    "disabled" -> { /* No-op */ }
                    else -> { // "default", "capture"
                        MPVLib.command(arrayOf("screenshot"))
                        state.showToast("Screenshot captured")
                    }
                }
            }

            val onLongPress: (() -> Unit)? = when (token.longPressActionId) {
                "capture" -> {
                    {
                        MPVLib.command(arrayOf("screenshot"))
                        state.showToast("Screenshot captured")
                    }
                }
                "open_menu" -> {
                    {
                        state.activeMenuPage = PlaybackMenuPage.CAT_TOOLS_MORE
                        state.threeDotMenuOpen = true
                    }
                }
                "disabled" -> null
                else -> { // "default", "capture_clean"
                    {
                        MPVLib.command(arrayOf("screenshot", "video"))
                        state.showToast("Clean frame captured")
                    }
                }
            }

            StudioActionDisc(
                token = token,
                isGlass = isGlass,
                onClick = onSingleTap,
                onLongClick = onLongPress
            ) { iconSize, tint ->
                Image(
                    painter = painterResource(StudioIconVariants.resolveDrawable(token, iconSet, R.drawable.ic_m3_screenshot)),
                    contentDescription = "Screenshot",
                    colorFilter = ColorFilter.tint(tint),
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        "equalizer" -> {
            val eqActive = state.equalizerPreset != "Flat" || token.isSimulatingActive
            val contentAlpha = 1.0f

            val onSingleTap: () -> Unit = {
                when (token.tapActionId) {
                    "open_panel" -> {
                        state.activeMenuPage = PlaybackMenuPage.AUDIO_EQUALIZER
                        state.threeDotMenuOpen = true
                    }
                    "reset_flat" -> {
                        state.applyEqualizerPreset("Flat")
                        state.showToast("Equalizer: Flat")
                        state.resetControlsTimeout()
                    }
                    "disabled" -> { /* No-op */ }
                    else -> { // "default", "cycle"
                        state.cycleEqualizer()
                        state.resetControlsTimeout()
                    }
                }
            }

            val onLongPress: (() -> Unit)? = when (token.longPressActionId) {
                "reset_flat" -> {
                    {
                        state.applyEqualizerPreset("Flat")
                        state.showToast("Equalizer: Flat")
                        state.resetControlsTimeout()
                    }
                }
                "cycle" -> {
                    {
                        state.cycleEqualizer()
                        state.resetControlsTimeout()
                    }
                }
                "disabled" -> null
                else -> { // "default", "open_panel"
                    {
                        state.activeMenuPage = PlaybackMenuPage.AUDIO_EQUALIZER
                        state.threeDotMenuOpen = true
                    }
                }
            }

            StudioActionDisc(
                token = token,
                isGlass = isGlass,
                active = eqActive,
                isToggleable = true,
                contentAlpha = contentAlpha,
                onClick = onSingleTap,
                onLongClick = onLongPress
            ) { iconSize, tint ->
                Image(
                    painter = painterResource(StudioIconVariants.resolveDrawable(token, iconSet, R.drawable.ic_m3_equalizer)),
                    contentDescription = "Equalizer",
                    colorFilter = ColorFilter.tint(tint),
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        "background_play" -> {
            val bgActive = state.backgroundPlay || token.isSimulatingActive
            val contentAlpha = 1.0f

            val onSingleTap: () -> Unit = {
                when (token.tapActionId) {
                    "open_menu" -> {
                        state.activeMenuPage = PlaybackMenuPage.CAT_AUDIO_SUBTITLES
                        state.threeDotMenuOpen = true
                    }
                    "disabled" -> { /* No-op */ }
                    else -> { // "default", "toggle"
                        state.toggleBackgroundPlay()
                        state.resetControlsTimeout()
                    }
                }
            }

            val onLongPress: (() -> Unit)? = when (token.longPressActionId) {
                "toggle" -> {
                    {
                        state.toggleBackgroundPlay()
                        state.resetControlsTimeout()
                    }
                }
                "disabled" -> null
                else -> { // "default", "open_menu"
                    {
                        state.activeMenuPage = PlaybackMenuPage.CAT_AUDIO_SUBTITLES
                        state.threeDotMenuOpen = true
                    }
                }
            }

            StudioActionDisc(
                token = token,
                isGlass = isGlass,
                active = bgActive,
                isToggleable = true,
                contentAlpha = contentAlpha,
                onClick = onSingleTap,
                onLongClick = onLongPress
            ) { iconSize, tint ->
                val isSlashed = token.inactiveIconVariant == StudioInactiveIconVariant.SLASHED
                val baseBgRes = StudioIconVariants.resolveDrawable(token, iconSet, R.drawable.ic_m3_background_play)
                val bgRes = if (bgActive) {
                    baseBgRes
                } else {
                    if (isSlashed) R.drawable.ic_m3_headset_off else baseBgRes
                }

                Image(
                    painter = painterResource(bgRes),
                    contentDescription = "Background Play",
                    colorFilter = ColorFilter.tint(tint),
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        "video_rotation_flip" -> {
            val isAltered = (state.videoRotate != 0 || state.isFlippedHorizontally) || token.isSimulatingActive
            val contentAlpha = 1.0f

            fun cycleRotation() {
                val nextAngle = (state.videoRotate + 90) % 360
                state.setVideoRotation(nextAngle)
                state.showToast("Video Rotation: $nextAngle°")
            }

            val onSingleTap: () -> Unit = {
                when (token.tapActionId) {
                    "toggle_flip" -> {
                        state.toggleHorizontalFlip()
                        state.showToast(if (state.isFlippedHorizontally) "Mirror: Flipped" else "Mirror: Normal")
                    }
                    "open_menu" -> {
                        state.activeMenuPage = PlaybackMenuPage.VIDEO_ROTATION
                        state.threeDotMenuOpen = true
                    }
                    "reset" -> {
                        state.resetRotationAndFlip()
                        state.showToast("Rotation & Mirror: Reset")
                    }
                    "disabled" -> { /* No-op */ }
                    else -> { // "default", "cycle_90"
                        cycleRotation()
                    }
                }
            }

            val onLongPress: (() -> Unit)? = when (token.longPressActionId) {
                "reset" -> {
                    {
                        state.resetRotationAndFlip()
                        state.showToast("Rotation & Mirror: Reset")
                    }
                }
                "toggle_flip" -> {
                    {
                        state.toggleHorizontalFlip()
                        state.showToast(if (state.isFlippedHorizontally) "Mirror: Flipped" else "Mirror: Normal")
                    }
                }
                "cycle_90" -> {
                    {
                        cycleRotation()
                    }
                }
                "disabled" -> null
                else -> { // "default", "open_menu"
                    {
                        state.activeMenuPage = PlaybackMenuPage.VIDEO_ROTATION
                        state.threeDotMenuOpen = true
                    }
                }
            }

            StudioActionDisc(
                token = token,
                isGlass = isGlass,
                active = isAltered,
                isToggleable = true,
                contentAlpha = contentAlpha,
                onClick = onSingleTap,
                onLongClick = onLongPress
            ) { iconSize, tint ->
                Image(
                    painter = painterResource(StudioIconVariants.resolveDrawable(token, iconSet, R.drawable.ic_screen_rotation_alt)),
                    contentDescription = "Rotate & Flip",
                    colorFilter = ColorFilter.tint(tint),
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        "interface_layout" -> {
            val onSingleTap: () -> Unit = {
                when (token.tapActionId) {
                    "open_menu" -> {
                        state.activeMenuPage = PlaybackMenuPage.ROOT
                        state.threeDotMenuOpen = true
                    }
                    "open_tools" -> {
                        state.activeMenuPage = PlaybackMenuPage.CAT_TOOLS_MORE
                        state.threeDotMenuOpen = true
                    }
                    "disabled" -> { /* No-op */ }
                    else -> { // "default", "open_interface"
                        state.activeMenuPage = PlaybackMenuPage.INTERFACE_ICONS
                        state.threeDotMenuOpen = true
                    }
                }
            }

            val onLongPress: (() -> Unit)? = when (token.longPressActionId) {
                "open_tools" -> {
                    {
                        state.activeMenuPage = PlaybackMenuPage.CAT_TOOLS_MORE
                        state.threeDotMenuOpen = true
                    }
                }
                "open_interface" -> {
                    {
                        state.activeMenuPage = PlaybackMenuPage.INTERFACE_ICONS
                        state.threeDotMenuOpen = true
                    }
                }
                "disabled" -> null
                else -> { // "default", "open_menu"
                    {
                        state.activeMenuPage = PlaybackMenuPage.ROOT
                        state.threeDotMenuOpen = true
                    }
                }
            }

            StudioActionDisc(
                token = token,
                isGlass = isGlass,
                onClick = onSingleTap,
                onLongClick = onLongPress
            ) { iconSize, tint ->
                Image(
                    painter = painterResource(StudioIconVariants.resolveDrawable(token, iconSet, R.drawable.ic_m3_interface_layout)),
                    contentDescription = "Controls Layout",
                    colorFilter = ColorFilter.tint(tint),
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        "media_info" -> {
            val onSingleTap: () -> Unit = {
                when (token.tapActionId) {
                    "disabled" -> { /* No-op */ }
                    else -> {
                        state.panelOpen = false
                        state.activeMenuPage = PlaybackMenuPage.MEDIA_INFO
                        state.threeDotMenuOpen = true
                    }
                }
            }
            val onLongPress: (() -> Unit)? = when (token.longPressActionId) {
                "disabled" -> null
                else -> {
                    {
                        state.panelOpen = false
                        state.activeMenuPage = PlaybackMenuPage.MEDIA_INFO
                        state.threeDotMenuOpen = true
                    }
                }
            }
            StudioActionDisc(
                token = token,
                isGlass = isGlass,
                onClick = onSingleTap,
                onLongClick = onLongPress
            ) { iconSize, tint ->
                Image(
                    painter = painterResource(StudioIconVariants.resolveDrawable(token, iconSet, R.drawable.ic_m3_media_info)),
                    contentDescription = "Media Info",
                    colorFilter = ColorFilter.tint(tint),
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        "share" -> {
            fun triggerShare() {
                state.videoPath?.let { path ->
                    val uri = androidx.core.content.FileProvider.getUriForFile(
                        context, "${context.packageName}.fileprovider", java.io.File(path)
                    )
                    val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = "video/*"
                        putExtra(android.content.Intent.EXTRA_STREAM, uri)
                        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    runCatching { context.startActivity(android.content.Intent.createChooser(intent, "Share video")) }
                }
            }

            fun copyVideoPath() {
                val path = state.videoPath ?: ""
                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                if (clipboard != null && path.isNotEmpty()) {
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Video Path", path))
                    state.showToast("Path copied to clipboard")
                } else {
                    state.showToast("No video path available")
                }
            }

            val onSingleTap: () -> Unit = {
                when (token.tapActionId) {
                    "copy_path" -> copyVideoPath()
                    "disabled" -> { /* No-op */ }
                    else -> triggerShare()
                }
            }

            val onLongPress: (() -> Unit)? = when (token.longPressActionId) {
                "share_video" -> { { triggerShare() } }
                "disabled" -> null
                else -> { { copyVideoPath() } }
            }

            StudioActionDisc(
                token = token,
                isGlass = isGlass,
                onClick = onSingleTap,
                onLongClick = onLongPress
            ) { iconSize, tint ->
                Image(
                    painter = painterResource(StudioIconVariants.resolveDrawable(token, iconSet, R.drawable.ic_m3_share)),
                    contentDescription = "Share",
                    colorFilter = ColorFilter.tint(tint),
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        "dropdown_chevron" -> {
            val chevronTapAction = token.tapActionId ?: "default"
            val onChevronClick: () -> Unit = when (chevronTapAction) {
                "open_shelf" -> {
                    {
                        state.quickHeaderPanelOpen = true
                        state.resetControlsTimeout()
                    }
                }
                "open_tools" -> {
                    {
                        state.activeMenuPage = PlaybackMenuPage.ROOT
                        state.threeDotMenuOpen = true
                        state.resetControlsTimeout()
                    }
                }
                "disabled" -> {
                    {}
                }
                else -> { // "default" -> toggle
                    {
                        state.quickHeaderPanelOpen = !state.quickHeaderPanelOpen
                        state.resetControlsTimeout()
                    }
                }
            }
            val chevronLongAction = token.longPressActionId ?: "default"
            val onChevronLongClick: (() -> Unit)? = when (chevronLongAction) {
                "toggle_panel" -> {
                    {
                        state.quickHeaderPanelOpen = !state.quickHeaderPanelOpen
                        state.resetControlsTimeout()
                    }
                }
                "open_interface" -> {
                    {
                        state.activeMenuPage = PlaybackMenuPage.INTERFACE_ICONS
                        state.threeDotMenuOpen = true
                    }
                }
                "disabled" -> null
                else -> { // "default", "open_tools"
                    {
                        state.activeMenuPage = PlaybackMenuPage.ROOT
                        state.threeDotMenuOpen = true
                    }
                }
            }
            val chevronRotation by animateFloatAsState(
                targetValue = if (state.quickHeaderPanelOpen) 180f else 0f,
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                label = "dropdownChevronRotation"
            )
            StudioActionDisc(
                token = token,
                isGlass = isGlass,
                onClick = onChevronClick,
                onLongClick = onChevronLongClick,
                active = state.quickHeaderPanelOpen,
                isToggleable = true
            ) { iconSize, tint ->
                Box(
                    modifier = Modifier.rotate(chevronRotation),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(StudioIconVariants.resolveDrawable(token, iconSet, R.drawable.ic_m3_dropdown_chevron)),
                        contentDescription = "Chevron",
                        colorFilter = ColorFilter.tint(tint),
                        modifier = Modifier.size(iconSize)
                    )
                }
            }
        }
        "floating_pin" -> {
            val onSingleTap: () -> Unit = {
                when (token.tapActionId) {
                    "open_shelf" -> {
                        state.bubbleGroupExpanded = true
                        state.showToast("Quick Bubbles: Expanded")
                    }
                    "open_tools" -> {
                        state.activeMenuPage = PlaybackMenuPage.CAT_TOOLS_MORE
                        state.threeDotMenuOpen = true
                    }
                    "disabled" -> { /* No-op */ }
                    else -> { // "default", "toggle_bubbles"
                        state.bubbleGroupExpanded = !state.bubbleGroupExpanded
                        state.showToast(if (state.bubbleGroupExpanded) "Quick Bubbles: Expanded" else "Quick Bubbles: Collapsed")
                    }
                }
            }

            val onLongPress: (() -> Unit)? = when (token.longPressActionId) {
                "open_tools" -> {
                    {
                        state.activeMenuPage = PlaybackMenuPage.CAT_TOOLS_MORE
                        state.threeDotMenuOpen = true
                    }
                }
                "toggle_bubbles" -> {
                    {
                        state.bubbleGroupExpanded = !state.bubbleGroupExpanded
                        state.showToast(if (state.bubbleGroupExpanded) "Quick Bubbles: Expanded" else "Quick Bubbles: Collapsed")
                    }
                }
                "disabled" -> null
                else -> { // "default", "open_interface"
                    {
                        state.activeMenuPage = PlaybackMenuPage.INTERFACE_ICONS
                        state.threeDotMenuOpen = true
                    }
                }
            }

            StudioActionDisc(
                token = token,
                isGlass = isGlass,
                onClick = onSingleTap,
                onLongClick = onLongPress,
                active = state.bubbleGroupExpanded,
                isToggleable = true
            ) { iconSize, tint ->
                Image(
                    painter = painterResource(StudioIconVariants.resolveDrawable(token, iconSet, R.drawable.ic_m3_floating_pin)),
                    contentDescription = "Floating Pin",
                    colorFilter = ColorFilter.tint(tint),
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        "quick_actions" -> {
            StudioQuickActionsInlineCapsule(
                token = token,
                isGlass = isGlass,
                isMorphe = isMorphe,
                state = state,
                onSwitchToPortrait = onSwitchToPortrait
            )
        }
        else -> {
            StudioActionDisc(token = token, isGlass = isGlass, onClick = {
                executeStudioAction(token.canonicalId, state, onBack, onSwitchToPortrait, context)
            }) { iconSize, tint ->
                val fontSize = (iconSize.value * 0.52f).coerceIn(8f, 26f).sp
                BasicText(token.label.take(2).uppercase(), style = TextStyle(color = tint, fontSize = fontSize, fontWeight = FontWeight.Bold))
            }
        }
    }
}


/**
 * Dispatches standard actions for all tokens (both Freedom & YouTube/Morphe).
 */
internal fun executeStudioAction(
    actionId: String,
    state: PlayerState,
    onBack: () -> Unit,
    onSwitchToPortrait: () -> Unit,
    context: android.content.Context
) {
    when (actionId) {
        "play_pause" -> state.togglePlay()
        "prev" -> {
            if (state.chapters.isNotEmpty()) {
                val target = state.chapters.lastOrNull { it.timeMs < state.positionMs - 1500 }
                if (target != null) {
                    state.positionMs = target.timeMs
                    MPVLib.command(arrayOf("seek", (target.timeMs / 1000.0).toString(), "absolute+exact"))
                    state.showToast("Chapter: ${target.title}")
                } else {
                    state.onPreviousVideo?.invoke(state.positionMs, state.durationMs)
                }
            } else {
                state.onPreviousVideo?.invoke(state.positionMs, state.durationMs)
            }
        }
        "prev_folder" -> {
            state.onPreviousFolderVideo?.invoke(state.positionMs, state.durationMs)
        }
        "next" -> {
            if (state.chapters.isNotEmpty()) {
                val target = state.chapters.firstOrNull { it.timeMs > state.positionMs + 1000 }
                if (target != null) {
                    state.positionMs = target.timeMs
                    MPVLib.command(arrayOf("seek", (target.timeMs / 1000.0).toString(), "absolute+exact"))
                    state.showToast("Chapter: ${target.title}")
                } else {
                    state.onNextVideo?.invoke(state.positionMs, state.durationMs)
                }
            } else {
                state.onNextVideo?.invoke(state.positionMs, state.durationMs)
            }
        }
        "next_folder" -> {
            state.onNextFolderVideo?.invoke(state.positionMs, state.durationMs)
        }
        "super_button" -> {
            val modes = AspectMode.entries
            val nextIdx = (modes.indexOf(state.aspectMode) + 1) % modes.size
            state.aspectMode = modes[nextIdx]
            state.showToast("Aspect: ${modes[nextIdx].label}")
        }
        "seek_back_10" -> { state.seekBy(-10_000); state.showToast("-10s") }
        "seek_fwd_10" -> { state.seekBy(10_000); state.showToast("+10s") }
        "back" -> onBack()
        "lock" -> { state.triggerHaptic(); state.isLocked = true }
        "rotate" -> onSwitchToPortrait()
        "loop" -> { state.cycleLoop(); state.showToast("Loop: ${state.loopState}") }
        "speed" -> {
            state.cycleSpeed()
            val formatted = if (state.playbackSpeed % 1f == 0f) "${state.playbackSpeed.toInt()}x" else "${state.playbackSpeed}x"
            state.showToast("Speed: $formatted")
        }
        "mute" -> { state.toggleMute(); state.showToast(if (state.isMuted) "Muted" else "Unmuted") }
        "pip" -> PipHelper.enterPip(context as? Activity, state.isPlaying, state.videoAspectRatio)
        "overflow_menu" -> {
            state.panelOpen = false
            state.activeMenuPage = PlaybackMenuPage.ROOT
            state.threeDotMenuOpen = !state.threeDotMenuOpen
        }
        "cast" -> {
            state.activeMenuPage = PlaybackMenuPage.CAST
            state.threeDotMenuOpen = true
        }
        "subtitles" -> {
            state.subtitlesEnabled = !state.subtitlesEnabled
            MPVLib.command(arrayOf("cycle", "sub"))
            state.showToast(if (state.subtitlesEnabled) "Subtitles On" else "Subtitles Off")
        }
        "aspect_ratio" -> {
            val modes = AspectMode.entries
            val nextIdx = (modes.indexOf(state.aspectMode) + 1) % modes.size
            state.aspectMode = modes[nextIdx]
            state.showToast("Aspect: ${modes[nextIdx].label}")
        }
        "bookmark" -> {
            state.panelOpen = false
            state.quickHeaderPanelOpen = false
            state.pauseForOverlay()
            state.activeMenuPage = PlaybackMenuPage.ADD_BOOKMARK
            state.threeDotMenuOpen = true
        }
        "audio_track" -> {
            state.activeMenuPage = PlaybackMenuPage.AUDIO_TRACKS
            state.threeDotMenuOpen = true
        }
        "chapters", "chapter_pill" -> {
            state.threeDotMenuOpen = false
            val hasChapters = state.chapters.isNotEmpty()
            val targetTab = if (hasChapters) "chapters" else "bookmarks"
            state.togglePanel(targetTab)
        }
        "playlist" -> {
            state.threeDotMenuOpen = false
            state.quickHeaderPanelOpen = false
            val isQueueOpen = state.isLandscapeSidebarOpen &&
                (state.activePanelTab == "playlist" || state.activePanelTab == "folder")
            if (isQueueOpen) {
                state.isLandscapeSidebarOpen = false
            } else {
                state.openPanel("playlist")
            }
        }
        "screenshot" -> {
            MPVLib.command(arrayOf("screenshot"))
            state.showToast("Screenshot captured")
        }
        "equalizer" -> {
            state.activeMenuPage = PlaybackMenuPage.AUDIO_EQUALIZER
            state.threeDotMenuOpen = true
        }
        "background_play" -> {
            state.toggleBackgroundPlay()
        }
        "quality" -> {
            val ytSession = com.freedom.player.core.network.youtube.YouTubeSessionStore.getSession(state.videoPath)
            if (ytSession != null) {
                state.activeMenuPage = PlaybackMenuPage.YOUTUBE_QUALITY
                state.threeDotMenuOpen = true
            } else {
                state.showToast("Quality selection is available for YouTube streams")
            }
        }
        "hw_decoder" -> {
            state.activeMenuPage = PlaybackMenuPage.DECODER
            state.threeDotMenuOpen = true
        }
        "shuffle" -> {
            state.toggleShuffle()
        }
        "video_rotation_flip" -> {
            val nextAngle = (state.videoRotate + 90) % 360
            state.setVideoRotation(nextAngle)
        }
        "interface_layout" -> {
            state.activeMenuPage = PlaybackMenuPage.INTERFACE_ICONS
            state.threeDotMenuOpen = true
        }
        "media_info" -> {
            state.activeMenuPage = PlaybackMenuPage.MEDIA_INFO
            state.threeDotMenuOpen = true
        }
        "share" -> {
            state.videoPath?.let { path ->
                val uri = androidx.core.content.FileProvider.getUriForFile(
                    context, "${context.packageName}.fileprovider", java.io.File(path)
                )
                val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "video/*"
                    putExtra(android.content.Intent.EXTRA_STREAM, uri)
                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                runCatching { context.startActivity(android.content.Intent.createChooser(intent, "Share video")) }
            }
        }
        "dropdown_chevron" -> {
            state.quickHeaderPanelOpen = !state.quickHeaderPanelOpen
        }
        "floating_pin" -> {
            state.bubbleGroupExpanded = !state.bubbleGroupExpanded
            state.showToast(if (state.bubbleGroupExpanded) "Quick Bubbles: Expanded" else "Quick Bubbles: Collapsed")
        }
    }
}

