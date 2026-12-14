package com.freedom.player.core.ui.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import com.freedom.player.core.ui.components.edgeFade
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.ui.components.SuperButtonPhosphorIcon
import com.freedom.player.core.ui.components.SuperButtonReticleIcon
import com.freedom.player.core.ui.components.FloatingSilhouetteIcon
import com.freedom.player.core.ui.components.LocalPlayerTextShadow
import com.freedom.player.core.ui.components.LocalPlayerIconShadow
import com.freedom.player.core.ui.components.StudioPillSizing
import com.freedom.player.core.ui.components.PlayerShadowTokens
import com.freedom.player.core.ui.components.FreedomPill
import com.freedom.player.core.ui.components.FreedomProgressBar
import com.freedom.player.core.ui.components.PillShape
import com.freedom.player.core.ui.components.PillSpec
import com.freedom.player.core.ui.components.PillRecipe
import com.freedom.player.core.ui.components.StudioActiveOverlayIndicators
import com.freedom.player.core.ui.components.StudioActiveStateResolver
import com.freedom.player.core.ui.components.toUiPillSpec
import com.freedom.player.core.ui.components.SeekbarPinDefaults
import com.freedom.player.core.ui.components.isCircularPinSeekbarStyle
import com.freedom.player.core.ui.components.normalizeSeekbarPinStyle
import com.freedom.player.core.ui.components.parseSeekbarPinRadiusDp
import com.freedom.player.core.ui.components.resolveSeekbarPinColor
import com.freedom.player.core.data.*
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.R


/**
 * 16:9 Live Preview Box simulating actual landscape player geometry.
 */
@Composable
internal fun StudioPreviewContainer(
    config: StudioLayoutConfig,
    activeZoneId: String,
    selectedScrimId: String? = null,
    onSelectZone: (String) -> Unit = {},
    onSelectScrim: (String) -> Unit = {}
) {
    val geometry = rememberStudioDeviceGeometry()

    // True physical hardware dimensions & ratio of the host hardware
    val realLandscapeWidthDp = geometry.physicalWidthDp
    val realLandscapeHeightDp = geometry.physicalHeightDp
    val deviceAspectRatio = geometry.physicalAspectRatio
    var showCenterGuides by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(StudioDesignTokens.Surface1)
            .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.BorderHairline, RoundedCornerShape(20.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f, fill = false),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    "LIVE PREVIEW",
                    style = TextStyle(color = StudioDesignTokens.TextSecondary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(StudioDesignTokens.Surface3)
                        .border(0.5.dp, StudioDesignTokens.Hairline, RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    val r = ((deviceAspectRatio * 10).toInt()) / 10f
                    BasicText(
                        "${realLandscapeWidthDp.toInt()}×${realLandscapeHeightDp.toInt()}dp • ${r}:1",
                        style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 8.5.sp, fontWeight = FontWeight.Medium),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // Right side: Center Grid & Alignment Guide Toggle Pill
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (showCenterGuides) StudioDesignTokens.AccentPrimary.copy(alpha = 0.18f) else StudioDesignTokens.Surface3)
                    .border(
                        0.75.dp,
                        if (showCenterGuides) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline,
                        RoundedCornerShape(4.dp)
                    )
                    .clickable { showCenterGuides = !showCenterGuides }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    BasicText(
                        "⌖",
                        style = TextStyle(
                            color = if (showCenterGuides) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkMuted,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    BasicText(
                        if (showCenterGuides) "Guides ON" else "Guides",
                        style = TextStyle(
                            color = if (showCenterGuides) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkMuted,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(deviceAspectRatio)
                .clip(RoundedCornerShape(8.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF14141B), Color(0xFF09090D))
                    )
                )
                .border(1.dp, StudioDesignTokens.HairlineStrong, RoundedCornerShape(8.dp))
        ) {
            val previewWidthDp = maxWidth.value
            val previewHeightDp = maxHeight.value
            val scaleFactor = (previewHeightDp / realLandscapeHeightDp).coerceIn(0.2f, 1f)

            val shadowStyle = if (config.enableTextShadow) PlayerShadowTokens.TextShadow else null
            CompositionLocalProvider(
                LocalPlayerTextShadow provides shadowStyle,
                LocalPlayerIconShadow provides config.enableIconShadow
            ) {
                // Scaled physical insets derived dynamically from hardware geometry (matching CustomStudioChrome buffers)
                val hasSideNav = config.showNavBarInPlayer && geometry.navBarMarginDp > 0f
                val effectiveCutoutMarginDp = if (geometry.cutoutMarginDp > 0f) geometry.cutoutMarginDp + 4f else 8f
                val effectiveEndMarginDp = if (hasSideNav) {
                    geometry.navBarMarginDp + 8f
                } else {
                    8f
                }
                val scaledCutoutMargin = (effectiveCutoutMarginDp * scaleFactor).dp
                val scaledEndMargin = (effectiveEndMarginDp * scaleFactor).dp
                val scaledTopMargin = 0.dp
                val scaledBottomMargin = 0.dp

            val isGlass = config.headerButtonStyle == "glass"

            // Ambient Glow (Atmosphere: Reactive Bias Light)
            if (config.ambientGlowEnabled) {
                RenderStudioPreviewAmbientGlow(
                    config = config,
                    scaleFactor = scaleFactor
                )
            }

            // Parametric shadow paper scrims (Atmosphere)
            val previewScrims = config.scrims
            previewScrims.forEach { scrim ->
                RenderStudioPreviewScrim(
                    scrim = scrim,
                    scaleFactor = scaleFactor,
                    canvasHeightDp = realLandscapeHeightDp,
                    isSelected = scrim.id == selectedScrimId,
                    onClick = { onSelectScrim(scrim.id) }
                )
            }

            fun sectionBias(zoneId: String, defaultY: Float, defaultX: Float): BiasAlignment {
                val sec = config.sections.find { it.id == zoneId }
                val y = sec?.yPercent ?: defaultY
                val x = sec?.xPercent ?: defaultX
                return BiasAlignment(
                    horizontalBias = (x * 2f - 1f).coerceIn(-1f, 1f),
                    verticalBias = (y * 2f - 1f).coerceIn(-1f, 1f)
                )
            }

            fun sectionOffsetDp(zoneId: String): Dp {
                val sec = config.sections.find { it.id == zoneId }
                val rawOffset = sec?.yOffsetDp ?: 0f
                return (rawOffset * scaleFactor).dp
            }

            // Alignment Grid & Center Crosshair Guide Overlay (CAD / Photography Viewfinder)
            if (showCenterGuides) {
                val activeSection = config.sections.find { it.id == activeZoneId }
                val isXCentered = activeSection?.let { Math.abs(it.xPercent - 0.5f) < 0.02f } ?: (activeZoneId == StudioZoneId.CENTER_STAGE)
                val isYCentered = activeSection?.let { Math.abs(it.yPercent - 0.5f) < 0.02f } ?: (activeZoneId == StudioZoneId.CENTER_STAGE)

                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    val leftSafePx = scaledCutoutMargin.toPx().coerceIn(0f, w / 2f)
                    val rightSafePx = (w - scaledEndMargin.toPx()).coerceIn(w / 2f, w)

                    // Optical / Cinema Center Axis: True safe midpoint between camera cutout and navigation boundary
                    val cx = (leftSafePx + rightSafePx) / 2f
                    val cy = h / 2f

                    val guideColorInactive = Color.White.copy(alpha = 0.10f)
                    val guideColorCenter = Color.Cyan.copy(alpha = 0.35f)
                    val guideColorLocked = Color(0xFFFFCC00).copy(alpha = 0.75f)

                    val strokeWidthHairline = 1f
                    val strokeWidthCenter = 1.5f

                    // 1. Rule of Thirds hairlines (X at 33.3% and 66.7%)
                    drawLine(
                        color = guideColorInactive,
                        start = androidx.compose.ui.geometry.Offset(w * 0.333f, 0f),
                        end = androidx.compose.ui.geometry.Offset(w * 0.333f, h),
                        strokeWidth = strokeWidthHairline,
                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
                    )
                    drawLine(
                        color = guideColorInactive,
                        start = androidx.compose.ui.geometry.Offset(w * 0.667f, 0f),
                        end = androidx.compose.ui.geometry.Offset(w * 0.667f, h),
                        strokeWidth = strokeWidthHairline,
                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
                    )

                    // 2. Horizontal Thirds (Y at 33.3% and 66.7%)
                    drawLine(
                        color = guideColorInactive,
                        start = androidx.compose.ui.geometry.Offset(0f, h * 0.333f),
                        end = androidx.compose.ui.geometry.Offset(w, h * 0.333f),
                        strokeWidth = strokeWidthHairline,
                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
                    )
                    drawLine(
                        color = guideColorInactive,
                        start = androidx.compose.ui.geometry.Offset(0f, h * 0.667f),
                        end = androidx.compose.ui.geometry.Offset(w, h * 0.667f),
                        strokeWidth = strokeWidthHairline,
                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
                    )

                    // 3. Center Horizontal Axis (Y = 50%)
                    drawLine(
                        color = if (isYCentered) guideColorLocked else guideColorCenter,
                        start = androidx.compose.ui.geometry.Offset(0f, cy),
                        end = androidx.compose.ui.geometry.Offset(w, cy),
                        strokeWidth = strokeWidthCenter,
                        pathEffect = if (isYCentered) null else androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
                    )

                    // 4. Center Vertical Axis (Optical Safe Center / YouTube Alignment Axis)
                    drawLine(
                        color = if (isXCentered) guideColorLocked else guideColorCenter,
                        start = androidx.compose.ui.geometry.Offset(cx, 0f),
                        end = androidx.compose.ui.geometry.Offset(cx, h),
                        strokeWidth = strokeWidthCenter,
                        pathEffect = if (isXCentered) null else androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
                    )

                    // If physical screen 50% differs from optical safe center (e.g. asymmetrical 3-button navbar),
                    // draw a subtle secondary hairline at physical chassis 50% for CAD reference
                    if (Math.abs(cx - w / 2f) > 2f) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.08f),
                            start = androidx.compose.ui.geometry.Offset(w / 2f, 0f),
                            end = androidx.compose.ui.geometry.Offset(w / 2f, h),
                            strokeWidth = strokeWidthHairline,
                            pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(2f, 4f))
                        )
                    }

                    // 5. Center Reticle Target (Dead Center Circle & Dot on Optical Center)
                    drawCircle(
                        color = if (isXCentered && isYCentered) Color(0xFFFFCC00) else Color.Cyan.copy(alpha = 0.65f),
                        radius = 7f,
                        center = androidx.compose.ui.geometry.Offset(cx, cy),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f)
                    )
                    drawCircle(
                        color = if (isXCentered && isYCentered) Color(0xFFFFCC00) else Color.Cyan,
                        radius = 2.5f,
                        center = androidx.compose.ui.geometry.Offset(cx, cy)
                    )

                    // 6. Safe Hardware Inset Boundary Hairlines (Yellow / CAD Style for Cutout & NavBar)
                    val guideColorSafeInset = Color(0xFFFFCC00).copy(alpha = 0.85f)
                    val guideColorSafeInsetDashed = Color(0xFFFFCC00).copy(alpha = 0.50f)

                    // Safe Inset Shaded Zone (Between Camera Cutout and NavBar boundary)
                    drawRect(
                        color = Color(0xFFFFCC00).copy(alpha = 0.035f),
                        topLeft = androidx.compose.ui.geometry.Offset(leftSafePx, 0f),
                        size = androidx.compose.ui.geometry.Size((rightSafePx - leftSafePx).coerceAtLeast(0f), h)
                    )

                    // Left Safe Boundary Line (Camera Cutout Side)
                    drawLine(
                        color = guideColorSafeInsetDashed,
                        start = androidx.compose.ui.geometry.Offset(leftSafePx, 0f),
                        end = androidx.compose.ui.geometry.Offset(leftSafePx, h),
                        strokeWidth = 1.5f,
                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
                    )
                    // Left Boundary Tick Marks
                    drawLine(
                        color = guideColorSafeInset,
                        start = androidx.compose.ui.geometry.Offset(leftSafePx - 4f, 0f),
                        end = androidx.compose.ui.geometry.Offset(leftSafePx + 4f, 0f),
                        strokeWidth = 2f
                    )
                    drawLine(
                        color = guideColorSafeInset,
                        start = androidx.compose.ui.geometry.Offset(leftSafePx - 4f, h),
                        end = androidx.compose.ui.geometry.Offset(leftSafePx + 4f, h),
                        strokeWidth = 2f
                    )

                    // Right Safe Boundary Line (Navigation Bar Side)
                    drawLine(
                        color = guideColorSafeInsetDashed,
                        start = androidx.compose.ui.geometry.Offset(rightSafePx, 0f),
                        end = androidx.compose.ui.geometry.Offset(rightSafePx, h),
                        strokeWidth = 1.5f,
                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
                    )
                    // Right Boundary Tick Marks
                    drawLine(
                        color = guideColorSafeInset,
                        start = androidx.compose.ui.geometry.Offset(rightSafePx - 4f, 0f),
                        end = androidx.compose.ui.geometry.Offset(rightSafePx + 4f, 0f),
                        strokeWidth = 2f
                    )
                    drawLine(
                        color = guideColorSafeInset,
                        start = androidx.compose.ui.geometry.Offset(rightSafePx - 4f, h),
                        end = androidx.compose.ui.geometry.Offset(rightSafePx + 4f, h),
                        strokeWidth = 2f
                    )

                    // Subtle hardware camera cutout glyph on left
                    if (geometry.hasCutout && leftSafePx > 8f) {
                        drawCircle(
                            color = Color(0xFFFFCC00).copy(alpha = 0.40f),
                            radius = 4.5f,
                            center = androidx.compose.ui.geometry.Offset(leftSafePx / 2f, h / 2f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1f)
                        )
                    }

                    // Subtle navigation bar 3-dot indicator on right
                    if (config.showNavBarInPlayer && geometry.hasSideNav && (w - rightSafePx) > 8f) {
                        val navMidX = rightSafePx + (w - rightSafePx) / 2f
                        drawCircle(
                            color = Color(0xFFFFCC00).copy(alpha = 0.35f),
                            radius = 2f,
                            center = androidx.compose.ui.geometry.Offset(navMidX, h * 0.35f)
                        )
                        drawCircle(
                            color = Color(0xFFFFCC00).copy(alpha = 0.35f),
                            radius = 2f,
                            center = androidx.compose.ui.geometry.Offset(navMidX, h * 0.50f)
                        )
                        drawCircle(
                            color = Color(0xFFFFCC00).copy(alpha = 0.35f),
                            radius = 2f,
                            center = androidx.compose.ui.geometry.Offset(navMidX, h * 0.65f)
                        )
                    }
                }
            }

            val topHeaderTokens = config.getTokensForZone(StudioZoneId.TOP_HEADER)
            val toolShelfTokens = config.getTokensForZone(StudioZoneId.TOOL_SHELF)
            val centerStageTokens = config.getTokensForZone(StudioZoneId.CENTER_STAGE)
            val leftThumbTokens = config.getTokensForZone(StudioZoneId.LEFT_THUMB)
            val rightThumbTokens = config.getTokensForZone(StudioZoneId.RIGHT_THUMB)
            val aboveTokens = config.getTokensForZone(StudioZoneId.ABOVE_PROGRESS)
            val progressTokens = config.getTokensForZone(StudioZoneId.PROGRESS_BAR)
            val bottomTokens = config.getTokensForZone(StudioZoneId.BOTTOM_TRANSPORT)

            // ==================== ZONE 1: TOP HEADER ====================
            if (config.sections.any { it.id == StudioZoneId.TOP_HEADER }) {
                val topHeaderSection = config.sections.find { it.id == StudioZoneId.TOP_HEADER }
                val isEdgeToEdge = topHeaderSection?.boundsMode == StudioBoundsMode.EDGE_TO_EDGE
                val startPad = if (isEdgeToEdge) 0.dp else scaledCutoutMargin
                val endPad = if (isEdgeToEdge) 0.dp else scaledEndMargin

                PreviewZoneHighlight(
                    isActive = activeZoneId == StudioZoneId.TOP_HEADER,
                    onClick = { onSelectZone(StudioZoneId.TOP_HEADER) },
                    modifier = Modifier
                        .align(sectionBias(StudioZoneId.TOP_HEADER, 0.05f, 0.5f))
                        .offset(y = sectionOffsetDp(StudioZoneId.TOP_HEADER))
                        .fillMaxWidth()
                        .padding(start = startPad, end = endPad, top = scaledTopMargin)
                ) {
                    val titleToken = topHeaderTokens.find { it.canonicalId == "video_title" }
                    val elasticToken = topHeaderTokens.find { it.type == StudioTokenType.SPACER && it.spacerMode == StudioSpacerMode.ELASTIC }
                    val splitToken = titleToken ?: elasticToken
                    val topHeaderSpacing = ((config.sections.find { it.id == StudioZoneId.TOP_HEADER }?.itemSpacingDp ?: 8f) * scaleFactor).dp

                    if (splitToken != null) {
                        val splitIdx = topHeaderTokens.indexOf(splitToken)
                        val leftTokens = topHeaderTokens.take(splitIdx).filter { it.canonicalId != "video_title" && it != elasticToken }
                        val rightTokens = topHeaderTokens.drop(splitIdx + 1).filter { it.canonicalId != "video_title" && it != elasticToken }
                        val titleAlignment = titleToken?.alignment ?: StudioAlignment.LEFT

                        Row(
                            modifier = Modifier.fillMaxWidth().height((44f * scaleFactor).coerceAtLeast(18f).dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.wrapContentWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(topHeaderSpacing)
                            ) {
                                leftTokens.forEach { token ->
                                    PreviewTokenItem(token = token, iconSet = config.iconSet, isGlass = isGlass, scaleFactor = scaleFactor)
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 4.dp),
                                contentAlignment = when (titleAlignment) {
                                    StudioAlignment.CENTER -> Alignment.Center
                                    StudioAlignment.RIGHT -> Alignment.CenterEnd
                                    else -> Alignment.CenterStart
                                }
                            ) {
                                if (titleToken != null) {
                                    PreviewTokenItem(token = titleToken, iconSet = config.iconSet, isGlass = isGlass, scaleFactor = scaleFactor)
                                }
                            }

                            Row(
                                modifier = Modifier.wrapContentWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(topHeaderSpacing)
                            ) {
                                rightTokens.forEach { token ->
                                    PreviewTokenItem(token = token, iconSet = config.iconSet, isGlass = isGlass, scaleFactor = scaleFactor)
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth().height((44f * scaleFactor).coerceAtLeast(18f).dp),
                            horizontalArrangement = Arrangement.spacedBy((4f * scaleFactor).coerceAtLeast(1.5f).dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            topHeaderTokens.forEach { token ->
                                PreviewTokenItem(token = token, iconSet = config.iconSet, isGlass = isGlass, scaleFactor = scaleFactor)
                            }
                        }
                    }
                }
            }

            // ==================== ZONE 2: TOOL SHELF ====================
            if (config.sections.any { it.id == StudioZoneId.TOOL_SHELF }) {
                val toolShelfSection = config.sections.find { it.id == StudioZoneId.TOOL_SHELF }
                val isEdgeToEdge = toolShelfSection?.boundsMode == StudioBoundsMode.EDGE_TO_EDGE
                val startPad = if (isEdgeToEdge) 0.dp else scaledCutoutMargin
                val endPad = if (isEdgeToEdge) 0.dp else scaledEndMargin
                val leftTokens = toolShelfTokens.filter { it.alignment == StudioAlignment.LEFT || (it.alignment.isBlank() && it == toolShelfTokens.firstOrNull()) }
                val centerTokens = toolShelfTokens.filter { it.alignment == StudioAlignment.CENTER }
                val rightTokens = toolShelfTokens.filter { it.alignment == StudioAlignment.RIGHT }

                PreviewZoneHighlight(
                    isActive = activeZoneId == StudioZoneId.TOOL_SHELF,
                    onClick = { onSelectZone(StudioZoneId.TOOL_SHELF) },
                    modifier = Modifier
                        .align(sectionBias(StudioZoneId.TOOL_SHELF, 0.16f, 0.5f))
                        .offset(y = sectionOffsetDp(StudioZoneId.TOOL_SHELF))
                        .fillMaxWidth()
                        .padding(start = startPad, end = endPad)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left-aligned cluster
                        Row(
                            horizontalArrangement = Arrangement.spacedBy((4f * scaleFactor).coerceAtLeast(2f).dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            leftTokens.forEach { token ->
                                PreviewTokenItem(token = token, iconSet = config.iconSet, isGlass = isGlass, scaleFactor = scaleFactor)
                            }
                        }

                        Spacer(Modifier.weight(1f))

                        // Center-aligned cluster
                        if (centerTokens.isNotEmpty()) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy((4f * scaleFactor).coerceAtLeast(2f).dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                centerTokens.forEach { token ->
                                    PreviewTokenItem(token = token, iconSet = config.iconSet, isGlass = isGlass, scaleFactor = scaleFactor)
                                }
                            }
                            Spacer(Modifier.weight(1f))
                        }

                        // Right-aligned cluster
                        if (rightTokens.isNotEmpty()) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy((4f * scaleFactor).coerceAtLeast(2f).dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                rightTokens.forEach { token ->
                                    PreviewTokenItem(token = token, iconSet = config.iconSet, isGlass = isGlass, scaleFactor = scaleFactor)
                                }
                            }
                        }
                    }
                }
            }

            // ==================== ZONE 3: CENTER STAGE ====================
            if (config.sections.any { it.id == StudioZoneId.CENTER_STAGE }) {
                val centerSection = config.sections.find { it.id == StudioZoneId.CENTER_STAGE }
                val isEdgeToEdge = centerSection?.boundsMode == StudioBoundsMode.EDGE_TO_EDGE
                val startPad = if (isEdgeToEdge) 0.dp else scaledCutoutMargin
                val endPad = if (isEdgeToEdge) 0.dp else scaledEndMargin
                PreviewZoneHighlight(
                    isActive = activeZoneId == StudioZoneId.CENTER_STAGE,
                    onClick = { onSelectZone(StudioZoneId.CENTER_STAGE) },
                    modifier = Modifier
                        .align(sectionBias(StudioZoneId.CENTER_STAGE, 0.50f, 0.5f))
                        .offset(y = sectionOffsetDp(StudioZoneId.CENTER_STAGE))
                        .padding(start = startPad, end = endPad)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy((8f * scaleFactor).coerceAtLeast(3f).dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        centerStageTokens.forEach { token ->
                            PreviewTokenItem(token = token, iconSet = config.iconSet, isGlass = isGlass, isHero = true, scaleFactor = scaleFactor)
                        }
                    }
                }
            }

            // ==================== ZONE 5: LEFT THUMB STRIP ====================
            if (config.sections.any { it.id == StudioZoneId.LEFT_THUMB }) {
                val leftSection = config.sections.find { it.id == StudioZoneId.LEFT_THUMB }
                val isEdgeToEdge = leftSection?.boundsMode == StudioBoundsMode.EDGE_TO_EDGE
                PreviewZoneHighlight(
                    isActive = activeZoneId == StudioZoneId.LEFT_THUMB,
                    onClick = { onSelectZone(StudioZoneId.LEFT_THUMB) },
                    modifier = Modifier
                        .align(sectionBias(StudioZoneId.LEFT_THUMB, 0.70f, 0.02f))
                        .offset(y = sectionOffsetDp(StudioZoneId.LEFT_THUMB))
                        .padding(start = if (isEdgeToEdge) 0.dp else scaledCutoutMargin)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy((6f * scaleFactor).coerceAtLeast(2f).dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        leftThumbTokens.forEach { token ->
                            PreviewTokenItem(token = token, iconSet = config.iconSet, isGlass = isGlass, scaleFactor = scaleFactor, isVertical = true)
                        }
                    }
                }
            }

            // ==================== ZONE 6: RIGHT THUMB STRIP ====================
            if (config.sections.any { it.id == StudioZoneId.RIGHT_THUMB }) {
                val rightSection = config.sections.find { it.id == StudioZoneId.RIGHT_THUMB }
                val isEdgeToEdge = rightSection?.boundsMode == StudioBoundsMode.EDGE_TO_EDGE
                PreviewZoneHighlight(
                    isActive = activeZoneId == StudioZoneId.RIGHT_THUMB,
                    onClick = { onSelectZone(StudioZoneId.RIGHT_THUMB) },
                    modifier = Modifier
                        .align(sectionBias(StudioZoneId.RIGHT_THUMB, 0.70f, 0.98f))
                        .offset(y = sectionOffsetDp(StudioZoneId.RIGHT_THUMB))
                        .padding(end = if (isEdgeToEdge) 0.dp else scaledEndMargin)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy((6f * scaleFactor).coerceAtLeast(2f).dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        rightThumbTokens.forEach { token ->
                            PreviewTokenItem(token = token, iconSet = config.iconSet, isGlass = isGlass, scaleFactor = scaleFactor, isVertical = true)
                        }
                    }
                }
            }

            // ==================== ZONE 4: ABOVE PROGRESS BAR (DECOUPLED) ====================
            if (config.sections.any { it.id == StudioZoneId.ABOVE_PROGRESS }) {
                val aboveSection = config.sections.find { it.id == StudioZoneId.ABOVE_PROGRESS }
                val isEdgeToEdge = aboveSection?.boundsMode == StudioBoundsMode.EDGE_TO_EDGE
                val previewStartClearance = if (isEdgeToEdge) 0.dp else if (leftThumbTokens.isNotEmpty()) (16f * scaleFactor).dp + scaledCutoutMargin else scaledCutoutMargin
                val previewEndClearance = if (isEdgeToEdge) 0.dp else if (rightThumbTokens.isNotEmpty()) (16f * scaleFactor).dp + scaledEndMargin else scaledEndMargin
                val rigidStopper = aboveTokens.find { it.type == StudioTokenType.RIGID_STOPPER || it.type == StudioTokenType.STOPPER }

                if (rigidStopper != null) {
                    val stopperIdx = aboveTokens.indexOf(rigidStopper)
                    val leftTokens = aboveTokens.take(stopperIdx).filter { it.type != StudioTokenType.RIGID_STOPPER && it.type != StudioTokenType.STOPPER }
                    val rightTokens = aboveTokens.drop(stopperIdx + 1).filter { it.type != StudioTokenType.RIGID_STOPPER && it.type != StudioTokenType.STOPPER }

                    PreviewZoneHighlight(
                        isActive = activeZoneId == StudioZoneId.ABOVE_PROGRESS,
                        onClick = { onSelectZone(StudioZoneId.ABOVE_PROGRESS) },
                        modifier = Modifier
                            .align(sectionBias(StudioZoneId.ABOVE_PROGRESS, 0.78f, 0.5f))
                            .offset(y = sectionOffsetDp(StudioZoneId.ABOVE_PROGRESS))
                            .fillMaxWidth()
                            .padding(start = previewStartClearance, end = previewEndClearance)
                    ) {
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val totalW = maxWidth
                            val virtualWidth = totalW.value / scaleFactor
                            val barrierX = (clampStopperOffsetsDp(
                                stoppers = listOf(rigidStopper),
                                sectionTokens = aboveTokens,
                                totalSpanDp = virtualWidth,
                                itemSpacingDp = aboveSection?.itemSpacingDp ?: 8f,
                                isVertical = false,
                                isMasterGlass = isGlass
                            ).firstOrNull() ?: resolveStopperOffsetDp(rigidStopper, virtualWidth)).let {
                                (it * scaleFactor).dp.coerceIn(0.dp, totalW)
                            }

                            // Left Compartment
                            Box(
                                modifier = Modifier
                                    .width(barrierX)
                                    .align(Alignment.CenterStart)
                                    .padding(end = 2.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy((8f * scaleFactor).coerceAtLeast(2f).dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    leftTokens.forEach { token ->
                                        PreviewTokenItem(token = token, iconSet = config.iconSet, isGlass = isGlass, scaleFactor = scaleFactor)
                                    }
                                }
                            }

                            // Right Compartment
                            Box(
                                modifier = Modifier
                                    .width(totalW - barrierX)
                                    .align(Alignment.CenterEnd)
                                    .padding(start = 2.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy((8f * scaleFactor).coerceAtLeast(2f).dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    rightTokens.forEach { token ->
                                        PreviewTokenItem(token = token, iconSet = config.iconSet, isGlass = isGlass, scaleFactor = scaleFactor)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val hasElastic = aboveTokens.any { it.type == StudioTokenType.SPACER && it.spacerMode == StudioSpacerMode.ELASTIC }
                    val leftTokens = if (hasElastic) {
                        val elasticIdx = aboveTokens.indexOfFirst { it.type == StudioTokenType.SPACER && it.spacerMode == StudioSpacerMode.ELASTIC }
                        aboveTokens.take(elasticIdx).filter { it.type != StudioTokenType.SPACER || it.spacerMode != StudioSpacerMode.ELASTIC }
                    } else {
                        aboveTokens.filter { it.alignment == StudioAlignment.LEFT || (it.alignment.isBlank() && it == aboveTokens.firstOrNull()) }
                    }

                    val rightTokens = if (hasElastic) {
                        val elasticIdx = aboveTokens.indexOfFirst { it.type == StudioTokenType.SPACER && it.spacerMode == StudioSpacerMode.ELASTIC }
                        aboveTokens.drop(elasticIdx + 1).filter { it.type != StudioTokenType.SPACER || it.spacerMode != StudioSpacerMode.ELASTIC }
                    } else {
                        aboveTokens.filter { it.alignment == StudioAlignment.RIGHT }
                    }

                    val centerTokens = if (hasElastic) emptyList() else aboveTokens.filter { it.alignment == StudioAlignment.CENTER }

                    PreviewZoneHighlight(
                        isActive = activeZoneId == StudioZoneId.ABOVE_PROGRESS,
                        onClick = { onSelectZone(StudioZoneId.ABOVE_PROGRESS) },
                        modifier = Modifier
                            .align(sectionBias(StudioZoneId.ABOVE_PROGRESS, 0.78f, 0.5f))
                            .offset(y = sectionOffsetDp(StudioZoneId.ABOVE_PROGRESS))
                            .fillMaxWidth()
                            .padding(start = previewStartClearance, end = previewEndClearance)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy((8f * scaleFactor).coerceAtLeast(2f).dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                leftTokens.forEach { token ->
                                    PreviewTokenItem(token = token, iconSet = config.iconSet, isGlass = isGlass, scaleFactor = scaleFactor)
                                }
                            }

                            Spacer(Modifier.weight(1f))

                            if (centerTokens.isNotEmpty()) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy((8f * scaleFactor).coerceAtLeast(2f).dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    centerTokens.forEach { token ->
                                        PreviewTokenItem(token = token, iconSet = config.iconSet, isGlass = isGlass, scaleFactor = scaleFactor)
                                    }
                                }
                                Spacer(Modifier.weight(1f))
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy((8f * scaleFactor).coerceAtLeast(2f).dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                rightTokens.forEach { token ->
                                    PreviewTokenItem(token = token, iconSet = config.iconSet, isGlass = isGlass, scaleFactor = scaleFactor)
                                }
                            }
                        }
                    }
                }
            }

            // ==================== ZONE 7: DEDICATED PROGRESS BAR (DECOUPLED) ====================
            if (config.sections.any { it.id == StudioZoneId.PROGRESS_BAR }) {
                val progressSection = config.sections.find { it.id == StudioZoneId.PROGRESS_BAR }
                val isEdgeToEdge = progressSection?.boundsMode == StudioBoundsMode.EDGE_TO_EDGE
                val previewStartClearance = if (isEdgeToEdge) 0.dp else if (leftThumbTokens.isNotEmpty()) (16f * scaleFactor).dp + scaledCutoutMargin else scaledCutoutMargin
                val previewEndClearance = if (isEdgeToEdge) 0.dp else if (rightThumbTokens.isNotEmpty()) (16f * scaleFactor).dp + scaledEndMargin else scaledEndMargin

                PreviewZoneHighlight(
                    isActive = activeZoneId == StudioZoneId.PROGRESS_BAR,
                    onClick = { onSelectZone(StudioZoneId.PROGRESS_BAR) },
                    modifier = Modifier
                        .align(sectionBias(StudioZoneId.PROGRESS_BAR, 0.86f, 0.5f))
                        .offset(y = sectionOffsetDp(StudioZoneId.PROGRESS_BAR))
                        .fillMaxWidth()
                        .padding(start = previewStartClearance, end = previewEndClearance)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (progressTokens.isEmpty()) {
                            BasicText("01:24", style = TextStyle(color = Color.White.copy(alpha = 0.70f), fontSize = 7.5.sp))
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(3.dp)
                                    .background(Color.White.copy(alpha = 0.35f), RoundedCornerShape(2.dp))
                            )
                            BasicText("18:45", style = TextStyle(color = Color.White.copy(alpha = 0.70f), fontSize = 7.5.sp))
                        } else {
                            progressTokens.forEach { token ->
                                val itemMod = if (token.canonicalId == "seek_bar" || (token.canonicalId == "custom_slider" && token.sliderLengthMode == "flex")) Modifier.weight(1f) else Modifier
                                PreviewTokenItem(
                                    token = token,
                                    iconSet = config.iconSet,
                                    isGlass = isGlass,
                                    scaleFactor = scaleFactor,
                                    modifier = itemMod
                                )
                            }
                        }
                    }
                }
            }

            // ==================== ZONE 8: BOTTOM TRANSPORT (DECOUPLED) ====================
            if (config.sections.any { it.id == StudioZoneId.BOTTOM_TRANSPORT }) {
                val bottomTransportSection = config.sections.find { it.id == StudioZoneId.BOTTOM_TRANSPORT }
                val isEdgeToEdge = bottomTransportSection?.boundsMode == StudioBoundsMode.EDGE_TO_EDGE
                val startPad = if (isEdgeToEdge) 0.dp else scaledCutoutMargin
                val endPad = if (isEdgeToEdge) 0.dp else scaledEndMargin

                PreviewZoneHighlight(
                    isActive = activeZoneId == StudioZoneId.BOTTOM_TRANSPORT,
                    onClick = { onSelectZone(StudioZoneId.BOTTOM_TRANSPORT) },
                    modifier = Modifier
                        .align(sectionBias(StudioZoneId.BOTTOM_TRANSPORT, 0.94f, 0.5f))
                        .offset(y = sectionOffsetDp(StudioZoneId.BOTTOM_TRANSPORT))
                        .fillMaxWidth()
                        .padding(start = startPad, end = endPad, bottom = scaledBottomMargin)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy((6f * scaleFactor).coerceAtLeast(2f).dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        bottomTokens.forEach { token ->
                            PreviewTokenItem(token = token, iconSet = config.iconSet, isGlass = isGlass, scaleFactor = scaleFactor)
                        }
                    }
                }
            }

            // ==================== DYNAMIC CUSTOM SECTIONS ====================
            val customSections = config.sections.filter { it.id !in StudioZoneId.ALL }
            val safeCustomSections = customSections.filter { it.boundsMode != StudioBoundsMode.EDGE_TO_EDGE }
            val edgeCustomSections = customSections.filter { it.boundsMode == StudioBoundsMode.EDGE_TO_EDGE }

            if (safeCustomSections.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = scaledCutoutMargin,
                            end = scaledEndMargin,
                            top = scaledTopMargin,
                            bottom = scaledBottomMargin
                        )
                ) {
                    safeCustomSections.forEach { section ->
                        RenderPreviewCustomSection(
                            section = section,
                            config = config,
                            activeZoneId = activeZoneId,
                            onSelectZone = onSelectZone,
                            scaleFactor = scaleFactor,
                            previewWidthDp = previewWidthDp,
                            previewHeightDp = previewHeightDp,
                            isGlass = isGlass
                        )
                    }
                }
            }

            edgeCustomSections.forEach { section ->
                RenderPreviewCustomSection(
                    section = section,
                    config = config,
                    activeZoneId = activeZoneId,
                    onSelectZone = onSelectZone,
                    scaleFactor = scaleFactor,
                    previewWidthDp = previewWidthDp,
                    previewHeightDp = previewHeightDp,
                    isGlass = isGlass
                )
            }

            // ==================== CLEAN PLAYER PREVIEW ====================
            // Quick action bubbles and dropdown chevrons render solely as their resting
            // icon tokens inside their designated sections, without projecting an expanded
            // island slab across the preview canvas.

            // Hardware Simulation: Camera Punch-Hole Dot (Left edge, vertically centered)
            // Only rendered if the host device physically has a camera cutout!
            if (geometry.hasCutout) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 6.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF060609))
                        .border(0.75.dp, Color(0xFF2C2F3C), CircleShape)
                )
            }

            // Hardware Simulation: Navigation Indicators (Adapts to 3-button vs gesture navigation)
            when (geometry.navMode) {
                StudioNavMode.THREE_BUTTON -> {
                    // Right Edge: 3-Button Navigation Bar (Recents |||, Home ○, Back <)
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(scaledEndMargin.coerceAtLeast(16.dp))
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Recents glyph (|||)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(1.5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                repeat(3) {
                                    Box(
                                        modifier = Modifier
                                            .width(1.2.dp)
                                            .height(7.dp)
                                            .background(Color.White.copy(alpha = 0.30f), RoundedCornerShape(0.5.dp))
                                    )
                                }
                            }
                            // Home glyph (○)
                            Box(
                                modifier = Modifier
                                    .size(6.5.dp)
                                    .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                            )
                            // Back glyph (<)
                            BasicText(
                                "<",
                                style = TextStyle(
                                    color = Color.White.copy(alpha = 0.30f),
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
                StudioNavMode.GESTURE -> {
                    // Bottom edge: Thin gesture navigation handle (—)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 2.dp)
                            .width(36.dp)
                            .height(2.dp)
                            .clip(RoundedCornerShape(1.dp))
                            .background(Color.White.copy(alpha = 0.35f))
                    )
                }
                StudioNavMode.NONE -> {
                    // Immersive edge-to-edge
                }
            }
            }
        }
    }
}

/**
 * Renders a single dynamic custom section inside either the safe-inset Box or the edge-to-edge canvas.
 */
@Composable
private fun BoxScope.RenderPreviewCustomSection(
    section: StudioSection,
    config: StudioLayoutConfig,
    activeZoneId: String,
    onSelectZone: (String) -> Unit,
    scaleFactor: Float,
    previewWidthDp: Float,
    previewHeightDp: Float,
    isGlass: Boolean
) {
    val cXBias = (section.xPercent * 2f - 1f).coerceIn(-1f, 1f)
    val cYBias = section.yPercent * 2f - 1f
    val scaledSectionOffset = (section.yOffsetDp * scaleFactor).dp
    val isVertical = section.orientation == "vertical"

    val stoppers = section.tokens.filter { it.type == StudioTokenType.STOPPER || it.type == StudioTokenType.RIGID_STOPPER }
    val hasSeekbar = section.tokens.any { it.canonicalId == "seek_bar" }
    val isFullWidthShelf = stoppers.isNotEmpty() || hasSeekbar || section.boundsMode == StudioBoundsMode.EDGE_TO_EDGE

    val previewModifier = if (isVertical) {
        Modifier
            .align(BiasAlignment(cXBias, cYBias))
            .offset(y = scaledSectionOffset)
    } else if (isFullWidthShelf) {
        Modifier
            .align(BiasAlignment(0f, cYBias))
            .offset(y = scaledSectionOffset)
            .fillMaxWidth()
    } else {
        Modifier
            .align(BiasAlignment(cXBias, cYBias))
            .offset(y = scaledSectionOffset)
            .wrapContentSize()
    }

    val zonePadding = if (isFullWidthShelf) {
        PaddingValues(horizontal = 0.dp, vertical = if (activeZoneId == section.id) 3.dp else 2.dp)
    } else {
        PaddingValues(if (activeZoneId == section.id) 3.dp else 2.dp)
    }

    PreviewZoneHighlight(
        isActive = activeZoneId == section.id,
        onClick = { onSelectZone(section.id) },
        modifier = previewModifier,
        contentPadding = zonePadding
    ) {
        if (isVertical) {
            val sectionWrapHeight = (previewHeightDp * scaleFactor).dp
            BoxWithConstraints(
                modifier = Modifier
                    .wrapContentWidth()
                    .fillMaxHeight()
            ) {
                val rawTotalH = maxHeight
                val totalH = if (rawTotalH.value.isFinite() && rawTotalH.value > 0f) rawTotalH else sectionWrapHeight
                val virtualH = totalH.value / scaleFactor
                if (section.tokens.isEmpty()) {
                    BasicText(
                        section.title,
                        style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 7.5.sp, fontWeight = FontWeight.Bold)
                    )
                } else if (stoppers.isNotEmpty()) {
                    val stopperIndices = stoppers.map { section.tokens.indexOf(it) }
                    val stopperOffsets = clampStopperOffsetsDp(
                        stoppers = stoppers,
                        sectionTokens = section.tokens,
                        totalSpanDp = virtualH,
                        itemSpacingDp = section.itemSpacingDp,
                        isVertical = true,
                        isMasterGlass = isGlass
                    ).map { (it * scaleFactor).dp.coerceIn(0.dp, totalH) }

                    val firstIdx = stopperIndices.first()
                    val topTokens = section.tokens.take(firstIdx)
                    RenderPreviewVerticalCompartmentTokens(
                        tokens = topTokens,
                        startY = 0.dp,
                        endY = stopperOffsets.first(),
                        totalH = totalH,
                        scaleFactor = scaleFactor,
                        config = config,
                        isGlass = isGlass,
                        itemSpacingDp = section.itemSpacingDp
                    )

                    for (i in 0 until stoppers.size - 1) {
                        val startIdx = stopperIndices[i] + 1
                        val endIdx = stopperIndices[i + 1]
                        val midTokens = section.tokens.subList(startIdx, endIdx)
                        RenderPreviewVerticalCompartmentTokens(
                            tokens = midTokens,
                            startY = stopperOffsets[i],
                            endY = stopperOffsets[i + 1],
                            totalH = totalH,
                            scaleFactor = scaleFactor,
                            config = config,
                            isGlass = isGlass,
                            itemSpacingDp = section.itemSpacingDp
                        )
                    }

                    val lastIdx = stopperIndices.last()
                    val tailTokens = section.tokens.drop(lastIdx + 1)
                    RenderPreviewVerticalCompartmentTokens(
                        tokens = tailTokens,
                        startY = stopperOffsets.last(),
                        endY = totalH,
                        totalH = totalH,
                        scaleFactor = scaleFactor,
                        config = config,
                        isGlass = isGlass,
                        itemSpacingDp = section.itemSpacingDp
                    )

                    stopperOffsets.forEach { yPos ->
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .offset(y = (yPos - 1.dp).coerceAtLeast(0.dp))
                                .height(1.5.dp)
                                .width((16f * scaleFactor).coerceIn(10f, 18f).dp)
                                .background(Color(0xFFFF3344).copy(alpha = 0.85f), RoundedCornerShape(1.dp))
                        )
                    }
                } else {
                    RenderPreviewVerticalCompartmentTokens(
                        tokens = section.tokens,
                        startY = 0.dp,
                        endY = totalH,
                        totalH = totalH,
                        scaleFactor = scaleFactor,
                        config = config,
                        isGlass = isGlass,
                        itemSpacingDp = section.itemSpacingDp
                    )
                }
            }
        } else if (section.tokens.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(StudioDesignTokens.AccentPrimary.copy(alpha = 0.14f))
                    .border(0.75.dp, StudioDesignTokens.AccentPrimary.copy(alpha = 0.60f), RoundedCornerShape(2.dp)),
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    section.title,
                    style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 6.sp, fontWeight = FontWeight.Bold)
                )
            }
        } else if (stoppers.isNotEmpty()) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
            ) {
                val totalW = maxWidth
                val virtualW = totalW.value / scaleFactor
                val stopperIndices = stoppers.map { section.tokens.indexOf(it) }
                val stopperOffsets = clampStopperOffsetsDp(
                    stoppers = stoppers,
                    sectionTokens = section.tokens,
                    totalSpanDp = virtualW,
                    itemSpacingDp = section.itemSpacingDp,
                    isVertical = false,
                    isMasterGlass = isGlass
                ).map { (it * scaleFactor).dp.coerceIn(0.dp, totalW) }

                val firstIdx = stopperIndices.first()
                val leftTokens = section.tokens.take(firstIdx)
                RenderPreviewCompartmentTokens(
                    tokens = leftTokens,
                    startX = 0.dp,
                    endX = stopperOffsets.first(),
                    totalW = totalW,
                    scaleFactor = scaleFactor,
                    config = config,
                    isGlass = isGlass,
                    itemSpacingDp = section.itemSpacingDp,
                    isAfterStopper = false
                )

                for (i in 0 until stoppers.size - 1) {
                    val startIdx = stopperIndices[i] + 1
                    val endIdx = stopperIndices[i + 1]
                    val midTokens = section.tokens.subList(startIdx, endIdx)
                    RenderPreviewCompartmentTokens(
                        tokens = midTokens,
                        startX = stopperOffsets[i],
                        endX = stopperOffsets[i + 1],
                        totalW = totalW,
                        scaleFactor = scaleFactor,
                        config = config,
                        isGlass = isGlass,
                        itemSpacingDp = section.itemSpacingDp,
                        isAfterStopper = true
                    )
                }

                val lastIdx = stopperIndices.last()
                val rightTokens = section.tokens.drop(lastIdx + 1)
                RenderPreviewCompartmentTokens(
                    tokens = rightTokens,
                    startX = stopperOffsets.last(),
                    endX = totalW,
                    totalW = totalW,
                    scaleFactor = scaleFactor,
                    config = config,
                    isGlass = isGlass,
                    itemSpacingDp = section.itemSpacingDp,
                    isAfterStopper = true
                )

                stopperOffsets.forEach { xPos ->
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .offset(x = (xPos - 1.dp).coerceAtLeast(0.dp))
                            .width(1.5.dp)
                            .height((16f * scaleFactor).coerceIn(10f, 18f).dp)
                            .background(Color(0xFFFF3344).copy(alpha = 0.85f), RoundedCornerShape(1.dp))
                    )
                }
            }
        } else {
            val sectionWrapWidth = (previewWidthDp * scaleFactor).dp
            BoxWithConstraints(
                modifier = if (isFullWidthShelf) Modifier.fillMaxWidth().wrapContentHeight() else Modifier.wrapContentSize()
            ) {
                val rawTotalW = maxWidth
                val totalW = if (rawTotalW.value.isFinite() && rawTotalW.value > 0f) rawTotalW else sectionWrapWidth
                RenderPreviewCompartmentTokens(
                    tokens = section.tokens,
                    startX = 0.dp,
                    endX = totalW,
                    totalW = totalW,
                    scaleFactor = scaleFactor,
                    config = config,
                    isGlass = isGlass,
                    itemSpacingDp = section.itemSpacingDp
                )
            }
        }
    }
}


/**
 * Renders parametric shadow paper gradients inside the 16:9 preview canvas.
 */
@Composable
internal fun BoxScope.RenderStudioPreviewScrim(
    scrim: StudioScrim,
    scaleFactor: Float = 0.35f,
    canvasHeightDp: Float = 390f,
    isSelected: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val baseColor = runCatching { Color(android.graphics.Color.parseColor(scrim.colorHex)) }.getOrDefault(Color.Black)
    val scrimColor = baseColor.copy(alpha = scrim.opacity.coerceIn(0f, 1f))
    val resolvedPhysicalHeight = scrim.resolveHeightDp(canvasHeightDp)

    if (scrim.id == "scrim_youtube") {
        val clickMod = if (onClick != null) Modifier.clickable { onClick() } else Modifier
        val borderMod = if (isSelected) Modifier.border(1.5.dp, StudioDesignTokens.AccentPrimary) else Modifier
        val master = scrim.opacity.coerceIn(0f, 1f)
        val baseDimAlpha = 0.35f * master
        val startAlpha = 0.627f * master
        val centerAlpha = 0.063f * master
        val scrimHeightPreview = (resolvedPhysicalHeight * scaleFactor).dp.coerceIn(12.dp, 100.dp)

        val topBrush = Brush.verticalGradient(
            0.00f to baseColor.copy(alpha = startAlpha),
            0.80f to baseColor.copy(alpha = centerAlpha),
            1.00f to Color.Transparent
        )

        val bottomBrush = Brush.verticalGradient(
            0.00f to Color.Transparent,
            0.20f to baseColor.copy(alpha = centerAlpha),
            1.00f to baseColor.copy(alpha = startAlpha)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(borderMod)
                .then(clickMod)
        ) {
            // LAYER 1: Full-Screen Uniform Base Scrim (match_parent)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(baseColor.copy(alpha = baseDimAlpha))
            )
            // LAYER 2: Top Gradient Scrim
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(scrimHeightPreview)
                    .background(topBrush)
            )
            // LAYER 3: Bottom Gradient Scrim
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(scrimHeightPreview)
                    .background(bottomBrush)
            )
        }
        return
    }

    val heightDp = (resolvedPhysicalHeight * scaleFactor).dp.coerceIn(6.dp, 160.dp)
    val widthFrac = (scrim.widthPercent / 100f).coerceIn(0.1f, 1f)

    val yBias = if (scrim.yPercent <= 0.25f) -1f else if (scrim.yPercent >= 0.75f) 1f else (scrim.yPercent * 2f - 1f).coerceIn(-1f, 1f)
    val xBias = (scrim.xPercent * 2f - 1f).coerceIn(-1f, 1f)

    val brush = when {
        scrim.yPercent <= 0.25f -> {
            when (scrim.diffusion) {
                "uniform" -> Brush.verticalGradient(listOf(scrimColor, scrimColor))
                "linear" -> Brush.verticalGradient(listOf(scrimColor, Color.Transparent))
                else -> { // feathered (MPV cubic curve)
                    Brush.verticalGradient(
                        0.0f to scrimColor,
                        0.25f to scrimColor.copy(alpha = scrim.opacity * 0.90f),
                        0.55f to scrimColor.copy(alpha = scrim.opacity * 0.55f),
                        0.80f to scrimColor.copy(alpha = scrim.opacity * 0.20f),
                        1.0f to Color.Transparent
                    )
                }
            }
        }
        scrim.yPercent >= 0.75f -> {
            when (scrim.diffusion) {
                "uniform" -> Brush.verticalGradient(listOf(scrimColor, scrimColor))
                "linear" -> Brush.verticalGradient(listOf(Color.Transparent, scrimColor))
                else -> { // feathered (MPV cubic curve)
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.20f to scrimColor.copy(alpha = scrim.opacity * 0.20f),
                        0.45f to scrimColor.copy(alpha = scrim.opacity * 0.55f),
                        0.75f to scrimColor.copy(alpha = scrim.opacity * 0.90f),
                        1.0f to scrimColor
                    )
                }
            }
        }
        else -> {
            when (scrim.diffusion) {
                "uniform" -> Brush.verticalGradient(listOf(scrimColor, scrimColor))
                "linear" -> Brush.verticalGradient(listOf(Color.Transparent, scrimColor, Color.Transparent))
                else -> Brush.verticalGradient(listOf(Color.Transparent, scrimColor, Color.Transparent))
            }
        }
    }

    val clickMod = if (onClick != null) Modifier.clickable { onClick() } else Modifier
    val borderMod = if (isSelected) Modifier.border(1.5.dp, StudioDesignTokens.AccentPrimary) else Modifier

    Box(
        modifier = Modifier
            .align(BiasAlignment(xBias, yBias))
            .fillMaxWidth(widthFrac)
            .height(heightDp)
            .then(borderMod)
            .then(clickMod)
            .background(brush)
    )
}

/**
 * Renders the reactive Ambient Glow / Bias Lighting halo within the 16:9 Studio Preview.
 */
@Composable
internal fun BoxScope.RenderStudioPreviewAmbientGlow(
    config: StudioLayoutConfig,
    scaleFactor: Float = 0.35f
) {
    val glowColorHex = config.resolveAmbientGlowHex()
    val baseColor = runCatching { Color(android.graphics.Color.parseColor(glowColorHex)) }.getOrDefault(Color(0xFF4FC3F7))
    val intensity = config.ambientGlowIntensity.coerceIn(0.10f, 0.70f)
    val washColor = baseColor.copy(alpha = intensity)
    val spreadDp = (config.ambientGlowSpreadDp * scaleFactor).dp.coerceIn(10.dp, 60.dp)

    when (config.ambientGlowTarget) {
        "sides" -> {
            Box(modifier = Modifier.align(Alignment.CenterStart).fillMaxHeight().width(spreadDp).background(washColor))
            Box(modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(spreadDp).background(washColor))
        }
        "letterbox" -> {
            Box(modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().height(spreadDp).background(washColor))
            Box(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(spreadDp).background(washColor))
        }
        else -> {
            Box(modifier = Modifier.align(Alignment.CenterStart).fillMaxHeight().width(spreadDp).background(washColor))
            Box(modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(spreadDp).background(washColor))
            Box(modifier = Modifier.align(Alignment.TopCenter).padding(horizontal = spreadDp).fillMaxWidth().height(spreadDp).background(washColor))
            Box(modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = spreadDp).fillMaxWidth().height(spreadDp).background(washColor))
        }
    }
}


/**
 * Highlights the actively selected zone in the 16:9 preview container with high-contrast electric cyan (Issue 1).
 */
@Composable
internal fun PreviewZoneHighlight(
    isActive: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(if (isActive) 3.dp else 2.dp),
    content: @Composable () -> Unit
) {
    val clickMod = if (onClick != null) Modifier.clickable { onClick() } else Modifier

    Box(
        modifier = modifier
            .then(
                if (isActive) Modifier
                    .border(1.dp, StudioDesignTokens.AccentPrimary, RoundedCornerShape(6.dp))
                    .background(StudioDesignTokens.AccentPrimary.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                else Modifier
            )
            .padding(contentPadding)
            .then(clickMod)
    ) {
        content()
    }
}


/**
 * Mini-token representation rendered inside the 16:9 preview.
 */
@Composable
internal fun PreviewTokenItem(
    token: StudioToken,
    iconSet: String,
    isGlass: Boolean = true,
    isHero: Boolean = false,
    scaleFactor: Float = 0.35f,
    isVertical: Boolean = false,
    modifier: Modifier = Modifier,
    totalDimensionDp: Float = 800f,
    isFlushWithStopper: Boolean = false,
    config: StudioLayoutConfig = StudioLayoutConfig(),
    fixedSpacerScale: Float = 1.0f
) {
    when (token.type) {
        StudioTokenType.SEPARATOR -> {
            val sepColor = when (token.separatorColorMode) {
                "accent" -> StudioDesignTokens.AccentPrimary
                "muted" -> StudioDesignTokens.InkMuted
                else -> Color.White
            }.copy(alpha = token.separatorAlpha)
            Box(
                modifier = Modifier
                    .width((token.separatorWidthDp * scaleFactor).coerceAtLeast(1f).dp)
                    .height((token.separatorHeightDp * scaleFactor).coerceAtLeast(6f).dp)
                    .background(sepColor)
            )
        }
        StudioTokenType.SPACER -> {
            val isElastic = token.spacerMode == StudioSpacerMode.ELASTIC
            val safeDim = if (totalDimensionDp.isFinite() && totalDimensionDp > 0f) totalDimensionDp else 800f
            val resolvedW = if (isElastic) {
                token.minElasticWidthDp
            } else {
                (resolveSpacerWidthDp(token, safeDim) * fixedSpacerScale).coerceIn(2f, 800f)
            }
            val spacerSize = if (isElastic) {
                (token.minElasticWidthDp * scaleFactor).coerceIn(8f, 120f).dp
            } else {
                (resolvedW * scaleFactor).coerceIn(4f, 400f).dp
            }
            val labelText = if (isElastic) "⤢" else "↔${resolvedW.toInt()}d"
            val boxCrossSize = (22f * scaleFactor).coerceIn(10f, 24f).dp

            if (isVertical) {
                Box(
                    modifier = Modifier
                        .height(spacerSize)
                        .width(boxCrossSize)
                        .clip(RoundedCornerShape(3.dp))
                        .background(StudioDesignTokens.AccentPrimary.copy(alpha = 0.08f))
                        .border(
                            0.75.dp,
                            StudioDesignTokens.AccentPrimary.copy(alpha = 0.45f),
                            RoundedCornerShape(3.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        labelText,
                        style = TextStyle(
                            color = StudioDesignTokens.AccentPrimary.copy(alpha = 0.85f),
                            fontSize = 6.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .width(spacerSize)
                        .height(boxCrossSize)
                        .clip(RoundedCornerShape(3.dp))
                        .background(StudioDesignTokens.AccentPrimary.copy(alpha = 0.08f))
                        .border(
                            0.75.dp,
                            StudioDesignTokens.AccentPrimary.copy(alpha = 0.45f),
                            RoundedCornerShape(3.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        labelText,
                        style = TextStyle(
                            color = StudioDesignTokens.AccentPrimary.copy(alpha = 0.85f),
                            fontSize = 6.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                }
            }
        }
        StudioTokenType.STOPPER, StudioTokenType.RIGID_STOPPER -> {
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height((28f * scaleFactor).coerceAtLeast(14f).dp)
                    .background(Color(0xFFFF3344), RoundedCornerShape(1.dp))
            )
        }
        StudioTokenType.FURNITURE -> {
            when (token.canonicalId) {
                "video_title" -> {
                    val weight = when (token.fontWeightTier) {
                        "light" -> FontWeight.Light
                        "medium" -> FontWeight.Medium
                        "bold" -> FontWeight.Bold
                        else -> FontWeight.Normal
                    }
                    val titleFamily = if (token.isMonospace) androidx.compose.ui.text.font.FontFamily.Monospace else androidx.compose.ui.text.font.FontFamily.Default
                    val titleColor = when (token.fontColorMode) {
                        "accent" -> StudioDesignTokens.AccentPrimary
                        "amber" -> Color(0xFFF59E0B)
                        "muted" -> Color(0xFF94A3B8)
                        "cyan" -> Color(0xFF06B6D4)
                        else -> Color.White.copy(alpha = 0.85f)
                    }
                    val scaledSp = (token.effectiveFontSizeSp * scaleFactor).coerceAtLeast(7f).sp
                    val titleAlignment = when (token.alignment) {
                        StudioAlignment.CENTER -> TextAlign.Center
                        StudioAlignment.RIGHT -> TextAlign.End
                        else -> TextAlign.Start
                    }
                    val nudgeMod = if (token.horizontalOffsetDp != 0f) Modifier.offset(x = (token.horizontalOffsetDp * scaleFactor).dp) else Modifier
                    val maxW = token.resolveMaxTextWidthDp(totalDimensionDp)
                    val maxTextMod = if (maxW != null && maxW > 0f) {
                        Modifier.widthIn(max = (maxW * scaleFactor).dp)
                    } else Modifier

                    val overflowStyle = token.textOverflowStyle.ifBlank { StudioTextOverflow.ELLIPSIS }
                    val textOverflow = when (overflowStyle) {
                        StudioTextOverflow.FADE, StudioTextOverflow.CLIP, StudioTextOverflow.MARQUEE -> TextOverflow.Clip
                        else -> TextOverflow.Ellipsis
                    }

                    val effectiveLines = if (overflowStyle == StudioTextOverflow.MARQUEE) 1 else token.maxLines

                    val titleContent = @Composable {
                        var hasPreviewTitleOverflow by remember(token.maxLines, maxW) { mutableStateOf(false) }

                        @OptIn(ExperimentalFoundationApi::class)
                        val overflowModifier = when (overflowStyle) {
                            StudioTextOverflow.FADE -> Modifier.edgeFade(token.alignment, (20f * scaleFactor).dp, enabled = { hasPreviewTitleOverflow })
                            StudioTextOverflow.MARQUEE -> Modifier.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 1500)
                            else -> Modifier
                        }

                        BasicText(
                            "Sample Video Title.mp4",
                            style = TextStyle(
                                color = titleColor,
                                fontSize = scaledSp,
                                fontWeight = weight,
                                fontFamily = titleFamily,
                                textAlign = titleAlignment,
                                shadow = LocalPlayerTextShadow.current
                            ),
                            maxLines = effectiveLines,
                            overflow = textOverflow,
                            onTextLayout = { hasPreviewTitleOverflow = it.hasVisualOverflow },
                            modifier = Modifier.then(overflowModifier)
                        )
                    }

                    if (StudioPillSizing.isTokenPillVisible(token, isGlass)) {
                        Box(
                            modifier = Modifier
                                .then(nudgeMod)
                                .then(maxTextMod)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.White.copy(alpha = 0.12f))
                                .border(0.5.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(4.dp))
                                .padding(horizontal = (6f * scaleFactor).coerceAtLeast(3f).dp, vertical = (2f * scaleFactor).coerceAtLeast(1f).dp)
                        ) {
                            titleContent()
                        }
                    } else {
                        Box(modifier = Modifier.then(nudgeMod).then(maxTextMod)) {
                            titleContent()
                        }
                    }
                }
                "custom_slider" -> {
                    val isVert = token.sliderOrientation == "vertical"
                    val isFlex = token.sliderLengthMode == "flex" && !isVert && modifier != Modifier
                    val sliderLen = (token.sliderLengthDp.coerceIn(2f, 1000f) * scaleFactor).coerceAtLeast(4f).dp
                    val sliderThick = (token.sliderThicknessDp.coerceIn(2f, 8f) * scaleFactor).coerceAtLeast(1.5f).dp
                    val fallbackAccent = StudioDesignTokens.AccentPrimary
                    val accentColor = remember(token.sliderColorHex, fallbackAccent) {
                        try {
                            val hex = token.sliderColorHex
                            if (!hex.isNullOrBlank()) Color(android.graphics.Color.parseColor(hex))
                            else fallbackAccent
                        } catch (_: IllegalArgumentException) {
                            fallbackAccent
                        }
                    }
                    val trackBgColor = remember(token.sliderTrackColorHex) {
                        try {
                            val hex = token.sliderTrackColorHex
                            if (!hex.isNullOrBlank()) Color(android.graphics.Color.parseColor(hex))
                            else Color.White.copy(alpha = 0.28f)
                        } catch (_: IllegalArgumentException) {
                            Color.White.copy(alpha = 0.28f)
                        }
                    }
                    val hasPill = StudioPillSizing.isTokenPillVisible(token, isGlass)
                    val customPill = token.customPillSpec
                    val customSpec = if (token.pillContainerMode == StudioPillContainerMode.CUSTOM && customPill != null) {
                        customPill.toUiPillSpec()
                    } else null
                    val baseSpec = customSpec ?: config.resolveMasterPillSpec().toUiPillSpec()
                    val effectiveSpec = baseSpec.copy(
                        heightDp = null,
                        widthDp = null,
                        paddingHDp = if (hasPill) (8f * scaleFactor).coerceAtLeast(4f) else 2f,
                        paddingVDp = if (hasPill) (6f * scaleFactor).coerceAtLeast(3f) else 2f
                    )
                    val iconSizeDp = (14f * scaleFactor).coerceAtLeast(9f).dp
                    val iconRes = if (token.sliderIconMode == "custom" && !token.iconVariant.isNullOrBlank()) {
                        StudioIconVariants.resolveDrawable(token, iconSet)
                    } else {
                        val mappedId = when (token.sliderFunction) {
                            StudioSliderFunction.VOLUME -> "mute"
                            StudioSliderFunction.SPEED -> "speed"
                            StudioSliderFunction.SEEK -> "play_pause"
                            StudioSliderFunction.AUDIO_SYNC -> "audio_track"
                            StudioSliderFunction.SUB_SYNC -> "subtitles"
                            StudioSliderFunction.VIDEO_ZOOM -> "aspect_ratio"
                            else -> "equalizer"
                        }
                        StudioIconVariants.resolveDrawable(token.copy(id = mappedId, baseId = mappedId), iconSet)
                    }
                    val sampleText = when (token.sliderFunction) {
                        StudioSliderFunction.SPEED -> "1.2x"
                        StudioSliderFunction.AUDIO_SYNC, StudioSliderFunction.SUB_SYNC -> "+0.0s"
                        StudioSliderFunction.VIDEO_ZOOM -> "100%"
                        else -> "65%"
                    }

                    FreedomPill(spec = effectiveSpec, hasPill = hasPill, modifier = if (isFlex) modifier else Modifier) {
                        val iconView: @Composable () -> Unit = {
                            Image(
                                painter = painterResource(iconRes),
                                contentDescription = null,
                                colorFilter = ColorFilter.tint(com.freedom.player.core.ui.components.LocalFreedomPillContentColor.current),
                                modifier = Modifier.size(iconSizeDp)
                            )
                        }
                        val trackView: @Composable () -> Unit = {
                            if (isVert) {
                                Box(
                                    modifier = Modifier.width((sliderThick * 2.4f).coerceAtLeast(8.dp)).height(sliderLen),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(sliderThick)
                                            .fillMaxHeight()
                                            .background(trackBgColor, CircleShape)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(sliderThick)
                                            .fillMaxHeight(0.65f)
                                            .background(accentColor, CircleShape)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight(0.65f),
                                        contentAlignment = Alignment.TopCenter
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size((sliderThick * 2.2f).coerceAtLeast(6.dp))
                                                .background(accentColor, CircleShape)
                                        )
                                    }
                                }
                            } else {
                                Box(
                                    modifier = (if (isFlex) Modifier.weight(1f) else Modifier.width(sliderLen)).height((sliderThick * 2.4f).coerceAtLeast(8.dp)),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(sliderThick)
                                            .background(trackBgColor, CircleShape)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.65f)
                                            .height(sliderThick)
                                            .background(accentColor, CircleShape)
                                    )
                                    Box(
                                        modifier = Modifier.fillMaxWidth(0.65f),
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size((sliderThick * 2.2f).coerceAtLeast(6.dp))
                                                .background(accentColor, CircleShape)
                                        )
                                    }
                                }
                            }
                        }

                        if (isVert) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy((4f * scaleFactor).coerceAtLeast(2f).dp)
                            ) {
                                if (token.sliderIconPlacement == StudioSliderIconPlacement.START) iconView()
                                trackView()
                                if (token.sliderShowValue) {
                                    BasicText(sampleText, style = TextStyle(color = Color.White, fontSize = (8f * scaleFactor).coerceAtLeast(6f).sp, fontWeight = FontWeight.SemiBold))
                                }
                                if (token.sliderIconPlacement == StudioSliderIconPlacement.END) iconView()
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy((5f * scaleFactor).coerceAtLeast(2f).dp)
                            ) {
                                if (token.sliderIconPlacement == StudioSliderIconPlacement.START) iconView()
                                trackView()
                                if (token.sliderShowValue) {
                                    BasicText(sampleText, style = TextStyle(color = Color.White, fontSize = (8f * scaleFactor).coerceAtLeast(6f).sp, fontWeight = FontWeight.SemiBold))
                                }
                                if (token.sliderIconPlacement == StudioSliderIconPlacement.END) iconView()
                            }
                        }
                    }
                }
                "custom_stepper" -> {
                    val isVert = token.stepperOrientation == "vertical"
                    val fallbackAccent = StudioDesignTokens.AccentPrimary
                    val accentColor = remember(token.stepperColorHex, fallbackAccent) {
                        try {
                            val hex = token.stepperColorHex
                            if (!hex.isNullOrBlank()) Color(android.graphics.Color.parseColor(hex))
                            else fallbackAccent
                        } catch (_: IllegalArgumentException) {
                            fallbackAccent
                        }
                    }
                    val hasPill = StudioPillSizing.isTokenPillVisible(token, isGlass)
                    val customPill = token.customPillSpec
                    val customSpec = if (token.pillContainerMode == StudioPillContainerMode.CUSTOM && customPill != null) {
                        customPill.toUiPillSpec()
                    } else null
                    val baseSpec = customSpec ?: config.resolveMasterPillSpec().toUiPillSpec()
                    val effectiveSpec = baseSpec.copy(
                        heightDp = null,
                        widthDp = null,
                        paddingHDp = if (hasPill) (7f * scaleFactor).coerceAtLeast(3f) else 2f,
                        paddingVDp = if (hasPill) (4f * scaleFactor).coerceAtLeast(2f) else 2f
                    )
                    val stepVal = token.stepperStepSize ?: StudioStepperFunction.defaultStep(token.stepperFunction)
                    val centerSample = when (token.stepperFunction) {
                        StudioStepperFunction.SEEK -> "${stepVal.toInt()}s"
                        StudioStepperFunction.SUB_SYNC, StudioStepperFunction.AUDIO_SYNC -> "+0.0s"
                        StudioStepperFunction.SPEED -> "1.0x"
                        StudioStepperFunction.VOLUME -> "65%"
                        StudioStepperFunction.BRIGHTNESS -> "50%"
                        StudioStepperFunction.FRAME_STEP -> "1f"
                        StudioStepperFunction.CHAPTER -> "Ch 1"
                        else -> "10s"
                    }
                    val btnSize = (20f * scaleFactor).coerceAtLeast(12f).dp
                    val fontSp = (9.5f * scaleFactor).coerceAtLeast(7f).sp

                    FreedomPill(spec = effectiveSpec, hasPill = hasPill) {
                        val minusBtn: @Composable () -> Unit = {
                            Box(
                                modifier = Modifier
                                    .size(btnSize)
                                    .clip(CircleShape)
                                    .background(accentColor.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText("−", style = TextStyle(color = accentColor, fontSize = fontSp, fontWeight = FontWeight.Bold))
                            }
                        }
                        val plusBtn: @Composable () -> Unit = {
                            Box(
                                modifier = Modifier
                                    .size(btnSize)
                                    .clip(CircleShape)
                                    .background(accentColor.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText("+", style = TextStyle(color = accentColor, fontSize = fontSp, fontWeight = FontWeight.Bold))
                            }
                        }
                        val buttonMode = token.stepperButtonMode
                        if (buttonMode == "minus_only") {
                            minusBtn()
                        } else if (buttonMode == "plus_only") {
                            plusBtn()
                        } else if (isVert) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy((3f * scaleFactor).coerceAtLeast(1.5f).dp)
                            ) {
                                plusBtn()
                                if (token.stepperShowCenterLabel) {
                                    BasicText(centerSample, style = TextStyle(color = Color.White, fontSize = fontSp, fontWeight = FontWeight.SemiBold))
                                }
                                minusBtn()
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy((4f * scaleFactor).coerceAtLeast(2f).dp)
                            ) {
                                minusBtn()
                                if (token.stepperShowCenterLabel) {
                                    BasicText(centerSample, style = TextStyle(color = Color.White, fontSize = fontSp, fontWeight = FontWeight.SemiBold))
                                }
                                plusBtn()
                            }
                        }
                    }
                }
                "seek_bar" -> {
                    val seekStyle = config.progressBarStyle.ifBlank { "youtube" }.lowercase()
                    val isMxStyle = seekStyle == "mx"
                    val baseThicknessDp = when (config.progressBarThickness.lowercase()) {
                        "thin" -> if (isMxStyle) 5f else 1.8f
                        "thick" -> if (isMxStyle) 11f else 7f
                        "medium" -> if (isMxStyle) 8f else 4f
                        else -> config.progressBarThickness.removePrefix("custom_").toFloatOrNull()?.coerceIn(1f, 16f)
                            ?: if (isMxStyle) 8f else 4f
                    }
                    val barH = (baseThicknessDp * scaleFactor).coerceAtLeast(1.5f).dp
                    val containerHeight = (48f * scaleFactor).coerceAtLeast(16f).dp
                    val effectiveMod = if (modifier == Modifier) {
                        Modifier.width((120f * scaleFactor).coerceAtLeast(60f).dp)
                    } else {
                        modifier
                    }
                    val previewColors = LocalFreedomColors.current
                    val trackActiveColor = FreedomPalette.resolveProgressBarColor(
                        config.progressBarColorHex.ifBlank { "default" },
                        previewColors.playerAccent
                    )
                    val hasPill = StudioPillSizing.isTokenPillVisible(token, isGlass)
                    val customPill = token.customPillSpec
                    val customSpec = if (token.pillContainerMode == StudioPillContainerMode.CUSTOM && customPill != null) {
                        customPill.toUiPillSpec()
                    } else null
                    val baseSpec = customSpec ?: config.resolveMasterPillSpec().toUiPillSpec()
                    val effectiveSpec = baseSpec.copy(
                        heightDp = null,
                        widthDp = null,
                        widthPercent = 1.0f,
                        paddingHDp = if (hasPill) (10f * scaleFactor).coerceAtLeast(4f) else 0f,
                        paddingVDp = if (hasPill) (2f * scaleFactor).coerceAtLeast(1f) else 0f
                    )
                    val isCapsuleGroove = seekStyle == "capsule_groove"
                    Box(
                        modifier = effectiveMod.heightIn(min = containerHeight),
                        contentAlignment = Alignment.Center
                    ) {
                        FreedomPill(
                            spec = effectiveSpec,
                            hasPill = hasPill && !isCapsuleGroove,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val scaledThickness = (baseThicknessDp * scaleFactor).coerceIn(1f, 16f)
                            FreedomProgressBar(
                                progress = 0.28f,
                                onSeek = {},
                                activeColor = trackActiveColor,
                                style = seekStyle,
                                thicknessMode = "custom_$scaledThickness",
                                pinStyle = config.progressBarPinStyle,
                                pinSizeMode = config.progressBarPinSize,
                                pinExcitedSizeMode = config.progressBarPinExcitedSize,
                                pinColorMode = config.progressBarPinColorHex,
                                capsuleHousingStyle = config.progressBarCapsuleHousing,
                                hasOuterPillHousing = hasPill,
                                outerPillSpec = if (hasPill && isCapsuleGroove) effectiveSpec else null,
                                themeAccentColor = previewColors.playerAccent,
                                tapToSeek = false,
                                enableFineScrubbing = false,
                                barContainerHeight = containerHeight,
                                interactive = false,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                "time_elapsed" -> {
                    val timeColor = when (token.fontColorMode) {
                        "accent" -> StudioDesignTokens.AccentPrimary
                        "amber" -> Color(0xFFF59E0B)
                        "muted" -> Color(0xFF94A3B8)
                        "cyan" -> Color(0xFF06B6D4)
                        else -> Color.White
                    }
                    val timeFamily = if (token.isMonospace) androidx.compose.ui.text.font.FontFamily.Monospace else androidx.compose.ui.text.font.FontFamily.Default
                    val timeWeight = when (token.fontWeightTier) {
                        "light" -> FontWeight.Light
                        "bold" -> FontWeight.Bold
                        else -> FontWeight.Medium
                    }
                    val (timeFontSp, timePadH, timePadV) = when (token.size) {
                        StudioTokenSize.S -> Triple((9f * scaleFactor).coerceAtLeast(6f).sp, 2.5.dp, 1.dp)
                        StudioTokenSize.L -> Triple((13f * scaleFactor).coerceAtLeast(8f).sp, 5.dp, 2.dp)
                        StudioTokenSize.XL -> Triple((16f * scaleFactor).coerceAtLeast(9f).sp, 7.dp, 2.5.dp)
                        else -> Triple((11f * scaleFactor).coerceAtLeast(7f).sp, 3.dp, 1.dp)
                    }
                    val txt = @Composable { BasicText("01:24", style = TextStyle(color = timeColor, fontSize = timeFontSp, fontWeight = timeWeight, fontFamily = timeFamily, shadow = LocalPlayerTextShadow.current)) }
                    if (StudioPillSizing.isTokenPillVisible(token, isGlass)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color.White.copy(alpha = 0.10f))
                                .border(0.5.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(3.dp))
                                .padding(horizontal = timePadH, vertical = timePadV)
                        ) { txt() }
                    } else txt()
                }
                "time_duration" -> {
                    val timeColor = when (token.fontColorMode) {
                        "accent" -> StudioDesignTokens.AccentPrimary
                        "amber" -> Color(0xFFF59E0B)
                        "muted" -> Color(0xFF94A3B8)
                        "cyan" -> Color(0xFF06B6D4)
                        else -> Color.White
                    }
                    val timeFamily = if (token.isMonospace) androidx.compose.ui.text.font.FontFamily.Monospace else androidx.compose.ui.text.font.FontFamily.Default
                    val timeWeight = when (token.fontWeightTier) {
                        "light" -> FontWeight.Light
                        "bold" -> FontWeight.Bold
                        else -> FontWeight.Medium
                    }
                    val (timeFontSp, timePadH, timePadV) = when (token.size) {
                        StudioTokenSize.S -> Triple((9f * scaleFactor).coerceAtLeast(6f).sp, 2.5.dp, 1.dp)
                        StudioTokenSize.L -> Triple((13f * scaleFactor).coerceAtLeast(8f).sp, 5.dp, 2.dp)
                        StudioTokenSize.XL -> Triple((16f * scaleFactor).coerceAtLeast(9f).sp, 7.dp, 2.5.dp)
                        else -> Triple((11f * scaleFactor).coerceAtLeast(7f).sp, 3.dp, 1.dp)
                    }
                    val txt = @Composable { BasicText("18:45", style = TextStyle(color = timeColor, fontSize = timeFontSp, fontWeight = timeWeight, fontFamily = timeFamily, shadow = LocalPlayerTextShadow.current)) }
                    if (StudioPillSizing.isTokenPillVisible(token, isGlass)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color.White.copy(alpha = 0.10f))
                                .border(0.5.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(3.dp))
                                .padding(horizontal = timePadH, vertical = timePadV)
                        ) { txt() }
                    } else txt()
                }
                "time_combined" -> {
                    val timeColor = when (token.fontColorMode) {
                        "accent" -> StudioDesignTokens.AccentPrimary
                        "amber" -> Color(0xFFF59E0B)
                        "muted" -> Color(0xFF94A3B8)
                        "cyan" -> Color(0xFF06B6D4)
                        else -> Color.White
                    }
                    val timeFamily = if (token.isMonospace) androidx.compose.ui.text.font.FontFamily.Monospace else androidx.compose.ui.text.font.FontFamily.Default
                    val timeWeight = when (token.fontWeightTier) {
                        "light" -> FontWeight.Light
                        "bold" -> FontWeight.Bold
                        else -> FontWeight.Medium
                    }
                    val (timeFontSp, timePadH, timePadV) = when (token.size) {
                        StudioTokenSize.S -> Triple((8f * scaleFactor).coerceAtLeast(5.5f).sp, 3.dp, 1.dp)
                        StudioTokenSize.L -> Triple((12f * scaleFactor).coerceAtLeast(8f).sp, 6.dp, 2.dp)
                        StudioTokenSize.XL -> Triple((15f * scaleFactor).coerceAtLeast(9f).sp, 8.dp, 2.5.dp)
                        else -> Triple((10f * scaleFactor).coerceAtLeast(6.5f).sp, 4.dp, 1.dp)
                    }
                    val txt = @Composable { BasicText("01:24 / 18:45", style = TextStyle(color = timeColor, fontSize = timeFontSp, fontWeight = timeWeight, fontFamily = timeFamily, shadow = LocalPlayerTextShadow.current)) }
                    if (StudioPillSizing.isTokenPillVisible(token, isGlass)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color.White.copy(alpha = 0.10f))
                                .border(0.5.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(3.dp))
                                .padding(horizontal = timePadH, vertical = timePadV)
                        ) { txt() }
                    } else txt()
                }
                else -> {
                    BasicText(token.label, style = TextStyle(color = Color.White, fontSize = 7.5.sp))
                }
            }
        }
        else -> {
            val effectiveFamily = StudioIconVariants.resolveEffectiveIconFamily(token, iconSet)
            val isPhosphor = effectiveFamily == StudioIconSet.PHOSPHOR
            val useSharp = effectiveFamily == StudioIconSet.YOUTUBE_CINEMA || effectiveFamily == StudioIconSet.MORPHE_YT

            val hasCustomIcon = !token.iconVariant.isNullOrBlank() && token.iconVariant != "default"
            val activeDrawable = if (token.canonicalId == "play_pause") {
                val (playRes, pauseRes) = StudioIconVariants.resolvePlayPauseDrawables(token, iconSet)
                if (token.isSimulatingActive) pauseRes else playRes
            } else if (token.canonicalId in setOf("hw_decoder", "speed") && !hasCustomIcon) {
                null
            } else {
                StudioIconVariants.resolveDrawable(token, iconSet)
            }
            val fallbackText = when (token.canonicalId) {
                "seek_back_10" -> "-10"
                "seek_fwd_10" -> "+10"
                "overflow_menu" -> "⋮"
                "cast" -> "📡"
                "bookmark" -> "🔖"
                "hw_decoder" -> if (token.isSimulatingActive) "SW" else "HW"
                "speed" -> if (token.isSimulatingActive) "1.5x" else "1x"
                "chapters", "chapter_pill" -> "≡"
                "dropdown_chevron" -> "⌄"
                "island_container" -> "⬭"
                else -> token.label.take(2).uppercase()
            }

            val effectiveDp = token.effectiveIconSizeDp(isHero)
            val customPill = token.customPillSpec
            val customSpec = if (token.pillContainerMode == StudioPillContainerMode.CUSTOM && customPill != null) {
                customPill.toUiPillSpec()
            } else null
            val baseSpec = customSpec ?: config.resolveMasterPillSpec().toUiPillSpec()
            val buttonHasPill = StudioPillSizing.isTokenPillVisible(token, isGlass)
            val actionMetrics = StudioPillSizing.resolveActionDiscMetrics(
                token = token,
                baseSpec = baseSpec,
                hasPill = buttonHasPill,
                isHero = isHero,
                scaleFactor = scaleFactor
            )
            val boxSize = actionMetrics.buttonBoxDp.dp
            val iconSize = actionMetrics.iconDp.dp
            val textSp = (effectiveDp * scaleFactor * 0.50f).sp
            val discDp = actionMetrics.discDp
            val previewActionPillSpec = baseSpec.copy(
                heightDp = actionMetrics.discDp,
                widthDp = actionMetrics.discDp,
                paddingHDp = 0f,
                paddingVDp = 0f,
                shape = actionMetrics.resolvedShape,
                cornerRadiusDp = actionMetrics.resolvedCornerRadiusDp
            )

            val stopperFlushOffset = if (isFlushWithStopper && !buttonHasPill) {
                val containerLeftPad = ((boxSize.value - iconSize.value) / 2f).coerceAtLeast(0f)
                val vectorIndent = if (token.canonicalId == "play_pause") (iconSize.value * (8f / 24f)) else 0f
                val clampedShift = (containerLeftPad + vectorIndent).coerceAtMost(containerLeftPad)
                (-clampedShift).dp
            } else 0.dp

            val combinedOffset = if (token.horizontalOffsetDp != 0f) {
                (token.horizontalOffsetDp * scaleFactor).dp + stopperFlushOffset
            } else {
                stopperFlushOffset
            }
            val nudgeMod = if (combinedOffset != 0.dp) Modifier.offset(x = combinedOffset) else Modifier

            if (token.canonicalId == "quick_actions") {
                val isSim = token.isSimulatingActive
                val leadCanonical = token.leadTokenId ?: "rotate"
                val leadHasPill = buttonHasPill
                val leadIconSize = iconSize
                val leadDiscDp = discDp

                val companionEffectiveDp = token.effectiveCompanionSizeDp(isHero)
                val companionHasPill = when (token.companionPillMode) {
                    StudioPillContainerMode.FRAMELESS -> false
                    StudioPillContainerMode.CUSTOM -> true
                    else -> leadHasPill
                }

                val companionCustomSpec = token.companionPillSpec?.toUiPillSpec()
                val companionBaseSpec = companionCustomSpec ?: baseSpec
                val companionToken = token.copy(sizeDp = companionEffectiveDp)
                val companionMetrics = StudioPillSizing.resolveActionDiscMetrics(
                    token = companionToken,
                    baseSpec = companionBaseSpec,
                    hasPill = companionHasPill,
                    isHero = isHero,
                    scaleFactor = scaleFactor
                )
                val companionIconSize = companionMetrics.iconDp.dp
                val companionDiscDp = companionMetrics.discDp
                val companionSpec = companionBaseSpec.copy(
                    heightDp = companionMetrics.discDp,
                    widthDp = companionMetrics.discDp,
                    paddingHDp = 0f,
                    paddingVDp = 0f,
                    shape = companionMetrics.resolvedShape,
                    cornerRadiusDp = companionMetrics.resolvedCornerRadiusDp
                )

                val themeAccent = LocalFreedomColors.current.playerAccent
                val leadToken = token.resolveQuickLeadToken()
                val leadVisuals = StudioActiveStateResolver.resolveActiveVisuals(
                    token = leadToken.copy(isSimulatingActive = isSim || leadToken.isSimulatingActive),
                    spec = previewActionPillSpec,
                    hasPill = leadHasPill,
                    isActive = isSim,
                    isToggleable = true,
                    themeAccent = themeAccent
                )
                val companionVisuals = StudioActiveStateResolver.resolveActiveVisuals(
                    token = token,
                    spec = companionSpec,
                    hasPill = companionHasPill,
                    isActive = isSim,
                    isToggleable = true,
                    themeAccent = themeAccent
                )
                val leadHasCustomIcon = !leadToken.iconVariant.isNullOrBlank() && leadToken.iconVariant != "default"
                val leadRes = if (leadCanonical in setOf("speed", "hw_decoder") && !leadHasCustomIcon) null else {
                    if (leadVisuals.isMorphFillActive) {
                        StudioIconVariants.resolveStateDrawable(leadToken, iconSet, isActive = true)
                    } else {
                        StudioIconVariants.resolveDrawable(leadToken, iconSet)
                    }
                }
                val leadText = when (leadCanonical) {
                    "speed" -> if (leadHasCustomIcon) null else if (isSim) "1.5x" else "1x"
                    "hw_decoder" -> if (leadHasCustomIcon) null else if (isSim) "SW" else "HW"
                    else -> null
                }

                Row(
                    modifier = Modifier.then(nudgeMod),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((6f * scaleFactor).dp)
                ) {
                    // 1. Lead Tool Button
                    val leadTint = leadVisuals.resolveContentTint(1.0f)
                    Box(
                        modifier = Modifier.size(boxSize.coerceAtLeast(leadDiscDp.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        FreedomPill(
                            spec = previewActionPillSpec,
                            hasPill = leadHasPill,
                            isActive = leadVisuals.isEffectiveActive,
                            activeColor = leadVisuals.pillActiveColor,
                            glowEnabled = leadVisuals.pillGlowEnabled,
                            isInvertActive = leadVisuals.isInvertActive,
                            isHaloRingActive = leadVisuals.isHaloRingActive,
                            indicatorColor = leadVisuals.indicatorColor
                        ) {
                            val leadInnerSize = if (leadHasPill) leadDiscDp.dp else boxSize
                            val leadFramelessBg = if (!leadHasPill && leadVisuals.isInvertActive) {
                                Modifier.background(leadVisuals.indicatorColor, CircleShape)
                            } else Modifier
                            val leadFramelessRing = if (!leadHasPill && leadVisuals.isHaloRingActive) {
                                Modifier.border((1.2f * scaleFactor).coerceAtLeast(0.8f).dp, leadVisuals.indicatorColor, CircleShape)
                            } else Modifier
                            Box(
                                modifier = Modifier
                                    .size(leadInnerSize)
                                    .then(leadFramelessBg)
                                    .then(leadFramelessRing),
                                contentAlignment = Alignment.Center
                            ) {
                                if (leadRes != null) {
                                    androidx.compose.foundation.Image(
                                        painter = painterResource(leadRes),
                                        contentDescription = null,
                                        colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(leadTint),
                                        modifier = Modifier.size(leadIconSize)
                                    )
                                } else if (leadText != null) {
                                    BasicText(
                                        leadText,
                                        style = TextStyle(
                                            color = leadTint,
                                            fontSize = (textSp.value * 0.9f).sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                } else {
                                    val fallbackRotateRes = StudioIconVariants.resolveDrawable(StudioToken("rotate"), iconSet)
                                    androidx.compose.foundation.Image(
                                        painter = painterResource(fallbackRotateRes),
                                        contentDescription = null,
                                        colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(leadTint),
                                        modifier = Modifier.size(leadIconSize)
                                    )
                                }
                                StudioActiveOverlayIndicators(
                                    visuals = leadVisuals,
                                    pillShape = previewActionPillSpec.shape,
                                    containerSizeDp = leadInnerSize.value,
                                    scaleFactor = scaleFactor
                                )
                            }
                        }
                    }

                    // 2. Expansion Arrow Button
                    val arrowRot = if (isSim) 90f else -90f
                    val chevronRes = StudioIconVariants.resolveDrawable(
                        token.resolveCompanionArrowToken(),
                        iconSet,
                        R.drawable.ic_m3_dropdown_chevron
                    )
                    val companionTint = companionVisuals.resolveContentTint(if (isSim) 0.95f else 0.85f)
                    Box(
                        modifier = Modifier.size(companionDiscDp.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        FreedomPill(
                            spec = companionSpec,
                            hasPill = companionHasPill,
                            isActive = companionVisuals.isEffectiveActive,
                            activeColor = companionVisuals.pillActiveColor,
                            glowEnabled = companionVisuals.pillGlowEnabled,
                            isInvertActive = companionVisuals.isInvertActive,
                            isHaloRingActive = companionVisuals.isHaloRingActive,
                            indicatorColor = companionVisuals.indicatorColor
                        ) {
                            val companionInnerSize = companionDiscDp.dp
                            Box(
                                modifier = Modifier.size(companionInnerSize),
                                contentAlignment = Alignment.Center
                            ) {
                                androidx.compose.foundation.Image(
                                    painter = painterResource(chevronRes),
                                    contentDescription = null,
                                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(companionTint),
                                    modifier = Modifier
                                        .size(companionIconSize)
                                        .rotate(arrowRot)
                                )
                            }
                        }
                    }
                }
            } else {
                val themeAccent = LocalFreedomColors.current.playerAccent
                val isStateful = StudioActionRegistry.isStatefulAction(token.canonicalId)
                val visuals = StudioActiveStateResolver.resolveActiveVisuals(
                    token = token,
                    spec = baseSpec,
                    hasPill = buttonHasPill,
                    isActive = false,
                    isToggleable = isStateful,
                    isAvailable = true,
                    themeAccent = themeAccent
                )
                val isSimActive = visuals.isEffectiveActive
                val previewTint = visuals.resolveContentTint(1.0f)

                if (token.canonicalId == "chapter_pill") {
                    val chapterIconSize = (effectiveDp * 0.65f).dp
                    val chapterFontSize = (effectiveDp * 0.52f).sp
                    val chapterPadH = (effectiveDp * 0.36f).dp
                    val chapterPadV = (effectiveDp * 0.18f).dp
                    val maxW = token.resolveMaxTextWidthDp(totalDimensionDp)
                    val maxTextMod = if (maxW != null && maxW > 0f) {
                        Modifier.widthIn(max = (maxW * scaleFactor).dp)
                    } else Modifier

                    val chapterSpec = baseSpec.copy(
                        paddingHDp = chapterPadH.value,
                        paddingVDp = if (baseSpec.heightDp != null) 0f else chapterPadV.value,
                        heightDp = baseSpec.heightDp?.let { it * scaleFactor }
                    )

                    Box(
                        modifier = Modifier
                            .then(nudgeMod)
                            .then(maxTextMod),
                        contentAlignment = Alignment.Center
                    ) {
                        FreedomPill(
                            spec = chapterSpec,
                            hasPill = buttonHasPill
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val chapterRes = StudioIconVariants.resolveDrawable(token, iconSet, R.drawable.ic_m3_chapters)
                                androidx.compose.foundation.Image(
                                    painter = painterResource(chapterRes),
                                    contentDescription = null,
                                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color.White),
                                    modifier = Modifier.size(chapterIconSize)
                                )
                                val chapterOverflowStyle = token.textOverflowStyle.ifBlank { StudioTextOverflow.ELLIPSIS }
                                val chapterTextOverflow = when (chapterOverflowStyle) {
                                    StudioTextOverflow.FADE, StudioTextOverflow.CLIP, StudioTextOverflow.MARQUEE -> TextOverflow.Clip
                                    else -> TextOverflow.Ellipsis
                                }

                                var hasPreviewChapterOverflow by remember { mutableStateOf(false) }

                                @OptIn(ExperimentalFoundationApi::class)
                                val chapterOverflowMod = when (chapterOverflowStyle) {
                                    StudioTextOverflow.FADE -> Modifier.edgeFade(StudioAlignment.LEFT, (16f * scaleFactor).dp, enabled = { hasPreviewChapterOverflow })
                                    StudioTextOverflow.MARQUEE -> Modifier.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 1500)
                                    else -> Modifier
                                }

                                BasicText(
                                    "Chapter 1: Intro",
                                    style = TextStyle(
                                        color = Color.White,
                                        fontSize = chapterFontSize,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    maxLines = 1,
                                    overflow = chapterTextOverflow,
                                    onTextLayout = { hasPreviewChapterOverflow = it.hasVisualOverflow },
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .then(chapterOverflowMod)
                                )
                            }
                        }
                    }
                } else if (token.canonicalId == "island_container") {
                    val radiusDp = token.resolveIslandCornerRadiusDp()
                    val padH = (token.resolveIslandPaddingHDp() * scaleFactor).dp
                    val padV = (token.resolveIslandPaddingVDp() * scaleFactor).dp
                    val gap = (token.resolveIslandSpacingDp() * scaleFactor).dp
                    val bgAlpha = token.resolveIslandBgAlpha()
                    val borderAlpha = token.resolveIslandBorderAlpha()
                    val borderWidth = (token.resolveIslandBorderWidthDp() * scaleFactor).dp

                    val (baseFill, baseBorder) = if (token.islandThemeMode == "inherit") {
                        val masterSpec = config.resolveMasterPillSpec().toUiPillSpec()
                        masterSpec.fillColor.copy(alpha = masterSpec.bgTopAlpha) to masterSpec.borderColor.copy(alpha = masterSpec.borderTopAlpha)
                    } else {
                        val c = if (token.customPillFillHex != null) {
                            runCatching { Color(android.graphics.Color.parseColor(token.customPillFillHex)) }.getOrDefault(Color.Black)
                        } else Color.Black
                        c.copy(alpha = bgAlpha) to Color.White.copy(alpha = borderAlpha)
                    }

                    val pillBg = baseFill
                    val pillBorder = if (token.islandFrostedGlass) {
                        baseBorder.copy(alpha = (baseBorder.alpha + 0.20f).coerceAtMost(0.9f))
                    } else baseBorder
                    val shape = RoundedCornerShape((radiusDp * scaleFactor).dp)

                    val innerTokens = token.resolveInnerTokens()

                    Box(
                        modifier = Modifier
                            .then(nudgeMod)
                            .clip(shape)
                            .background(pillBg)
                            .border(borderWidth, pillBorder, shape)
                            .padding(horizontal = padH, vertical = padV),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(gap)
                        ) {
                            innerTokens.forEach { childToken ->
                                when (childToken.canonicalId) {
                                    "video_title" -> {
                                        BasicText(
                                            "Sample Video Title.mp4",
                                            style = TextStyle(
                                                color = Color.White,
                                                fontSize = (11 * scaleFactor).sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    "time_elapsed", "time_duration", "time_combined" -> {
                                        val timeStr = when (childToken.canonicalId) {
                                            "time_elapsed" -> "01:24"
                                            "time_duration" -> "24:10"
                                            else -> "01:24 / 24:10"
                                        }
                                        BasicText(
                                            timeStr,
                                            style = TextStyle(
                                                color = Color.White.copy(alpha = 0.9f),
                                                fontSize = (10 * scaleFactor).sp,
                                                fontWeight = FontWeight.Medium
                                            ),
                                            maxLines = 1
                                        )
                                    }
                                    "chapter_pill" -> {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape((6 * scaleFactor).dp))
                                                .background(Color.White.copy(alpha = 0.18f))
                                                .padding(horizontal = (6 * scaleFactor).dp, vertical = (2 * scaleFactor).dp)
                                        ) {
                                            BasicText(
                                                "Ch 1: Intro",
                                                style = TextStyle(
                                                    color = Color.White,
                                                    fontSize = (9 * scaleFactor).sp,
                                                    fontWeight = FontWeight.Medium
                                                ),
                                                maxLines = 1
                                            )
                                        }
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
                                        val childHasPill = StudioPillSizing.isTokenPillVisible(childToken, isGlass)
                                        val childCustomSpec = if (childToken.pillContainerMode == StudioPillContainerMode.CUSTOM && childToken.customPillSpec != null) {
                                            childToken.customPillSpec!!.toUiPillSpec()
                                        } else null
                                        val childBaseSpec = childCustomSpec ?: baseSpec
                                        val childVisuals = StudioActiveStateResolver.resolveActiveVisuals(
                                            token = childToken,
                                            spec = childBaseSpec,
                                            hasPill = childHasPill,
                                            isActive = false,
                                            isToggleable = StudioActionRegistry.isStatefulAction(childToken.canonicalId),
                                            themeAccent = themeAccent
                                        )
                                        val childRes = if (childVisuals.isMorphFillActive) {
                                            StudioIconVariants.resolveStateDrawable(childToken, iconSet, isActive = true)
                                        } else {
                                            StudioIconVariants.resolveDrawable(childToken, iconSet)
                                        }
                                        val childIconSize = (effectiveDp * 0.85f * scaleFactor).dp
                                        val childDiscDp = (boxSize * 0.85f).value
                                        val childDiscSpec = childBaseSpec.copy(
                                            heightDp = childDiscDp,
                                            widthDp = childDiscDp,
                                            paddingHDp = 0f,
                                            paddingVDp = 0f,
                                            shape = PillShape.CIRCLE,
                                            cornerRadiusDp = childDiscDp / 2f
                                        )
                                        val childTint = childVisuals.resolveContentTint(1.0f)
                                        FreedomPill(
                                            spec = childDiscSpec,
                                            hasPill = childHasPill,
                                            isActive = childVisuals.isEffectiveActive,
                                            activeColor = childVisuals.pillActiveColor,
                                            glowEnabled = childVisuals.pillGlowEnabled,
                                            isInvertActive = childVisuals.isInvertActive,
                                            isHaloRingActive = childVisuals.isHaloRingActive,
                                            indicatorColor = childVisuals.indicatorColor
                                        ) {
                                            val childFramelessBg = if (!childHasPill && childVisuals.isInvertActive) {
                                                Modifier.background(childVisuals.indicatorColor, CircleShape)
                                            } else Modifier
                                            val childFramelessRing = if (!childHasPill && childVisuals.isHaloRingActive) {
                                                Modifier.border((1.0f * scaleFactor).coerceAtLeast(0.8f).dp, childVisuals.indicatorColor, CircleShape)
                                            } else Modifier
                                            Box(
                                                modifier = Modifier
                                                    .size(childDiscDp.dp)
                                                    .then(childFramelessBg)
                                                    .then(childFramelessRing),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (childToken.canonicalId == "quality") {
                                                    val qText = if (childToken.qualityDisplayMode == "tier") "FHD" else "1080"
                                                    val qFontSp = ((childToken.fontSizeSp ?: 10f) * scaleFactor).coerceIn(7f, 20f).sp
                                                    val qWeight = when (childToken.fontWeightTier) {
                                                        "thin" -> FontWeight.Thin
                                                        "light" -> FontWeight.Light
                                                        "normal" -> FontWeight.Normal
                                                        "medium" -> FontWeight.Medium
                                                        "semibold" -> FontWeight.SemiBold
                                                        "extrabold" -> FontWeight.ExtraBold
                                                        else -> FontWeight.Bold
                                                    }
                                                    BasicText(
                                                        text = qText,
                                                        style = TextStyle(
                                                            color = childTint,
                                                            fontSize = qFontSp,
                                                            fontWeight = qWeight,
                                                            shadow = if (!childHasPill && !childVisuals.isInvertActive) LocalPlayerTextShadow.current else null
                                                        ),
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                } else if (childRes != 0) {
                                                    androidx.compose.foundation.Image(
                                                        painter = painterResource(childRes),
                                                        contentDescription = null,
                                                        colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(childTint),
                                                        modifier = Modifier.size(childIconSize)
                                                    )
                                                } else {
                                                    BasicText(
                                                        childToken.canonicalId.take(2).uppercase(),
                                                        style = TextStyle(color = childTint, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                    )
                                                }
                                                StudioActiveOverlayIndicators(
                                                    visuals = childVisuals,
                                                    pillShape = PillShape.CIRCLE,
                                                    containerSizeDp = childDiscDp,
                                                    scaleFactor = scaleFactor
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val innerPreviewSizeDp = if (buttonHasPill) discDp else boxSize.value
                    val framelessBgModifier = if (!buttonHasPill && visuals.isInvertActive) {
                        Modifier.background(visuals.indicatorColor, CircleShape)
                    } else Modifier
                    val framelessHaloModifier = if (!buttonHasPill && visuals.isHaloRingActive) {
                        Modifier.border((1.2f * scaleFactor).coerceAtLeast(0.8f).dp, visuals.indicatorColor, CircleShape)
                    } else Modifier
                    Box(
                        modifier = Modifier
                            .then(nudgeMod)
                            .requiredSize(boxSize.coerceAtLeast(discDp.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        FreedomPill(
                            spec = previewActionPillSpec,
                            hasPill = buttonHasPill,
                            isActive = visuals.isEffectiveActive,
                            activeColor = visuals.pillActiveColor,
                            glowEnabled = visuals.pillGlowEnabled,
                            isInvertActive = visuals.isInvertActive,
                            isHaloRingActive = visuals.isHaloRingActive,
                            indicatorColor = visuals.indicatorColor
                        ) {
                            Box(
                                modifier = Modifier
                                    .requiredSize(innerPreviewSizeDp.dp)
                                    .then(framelessBgModifier)
                                    .then(framelessHaloModifier),
                                contentAlignment = Alignment.Center
                            ) {


                    val previewDrawable = when (token.canonicalId) {
                        "subtitles" -> {
                            val isSlashed = token.inactiveIconVariant == StudioInactiveIconVariant.SLASHED
                            if (visuals.isMorphFillActive) {
                                StudioIconVariants.resolveStateDrawable(token, iconSet, isSubtitleActive = true)
                            } else if (!isSimActive && isSlashed) {
                                if (isPhosphor) StudioIconVariants.getPhosphorDrawable("subtitles", token.iconWeight) else if (useSharp) R.drawable.ic_sharp_subtitles_off else R.drawable.ic_m3_subtitles_off
                            } else {
                                activeDrawable ?: StudioIconVariants.resolveDrawable(token, iconSet)
                            }
                        }
                        "mute" -> {
                            val isSlashed = token.inactiveIconVariant == StudioInactiveIconVariant.SLASHED
                            if (isSlashed && !isSimActive) {
                                activeDrawable ?: StudioIconVariants.resolveDrawable(token, iconSet)
                            } else {
                                StudioIconVariants.resolveStateDrawable(token, iconSet, isMuted = isSimActive)
                            }
                        }
                        "cast" -> {
                            if (visuals.isMorphFillActive) {
                                StudioIconVariants.resolveStateDrawable(token, iconSet, isCastConnected = true)
                            } else {
                                activeDrawable ?: StudioIconVariants.resolveDrawable(token, iconSet)
                            }
                        }
                        "lock" -> {
                            if (visuals.isMorphFillActive) {
                                StudioIconVariants.resolveStateDrawable(token, iconSet, isLocked = true)
                            } else {
                                activeDrawable ?: StudioIconVariants.resolveDrawable(token, iconSet)
                            }
                        }
                        "loop" -> {
                            StudioIconVariants.resolveStateDrawable(
                                token,
                                iconSet,
                                loopState = if (isSimActive) "one" else "off"
                            )
                        }
                        "bookmark" -> {
                            if (visuals.isMorphFillActive) {
                                StudioIconVariants.resolveStateDrawable(token, iconSet, isBookmarkSaved = true)
                            } else {
                                activeDrawable ?: StudioIconVariants.resolveDrawable(token, iconSet)
                            }
                        }
                        "background_play" -> {
                            val isSlashed = token.inactiveIconVariant == StudioInactiveIconVariant.SLASHED
                            if (!isSimActive && isSlashed) {
                                R.drawable.ic_m3_headset_off
                            } else if (visuals.isMorphFillActive) {
                                StudioIconVariants.resolveStateDrawable(token, iconSet, isActive = true)
                            } else {
                                activeDrawable ?: StudioIconVariants.resolveDrawable(token, iconSet)
                            }
                        }
                        else -> if (visuals.isMorphFillActive && activeDrawable != null) {
                            StudioIconVariants.resolveStateDrawable(token, iconSet, isActive = true)
                        } else {
                            activeDrawable
                        }
                    }

                    if (token.canonicalId == "quality") {
                        val qText = if (token.qualityDisplayMode == "tier") "FHD" else "1080"
                        val qFontSp = ((token.fontSizeSp ?: (iconSize.value * 0.46f)) * scaleFactor).coerceIn(8f, 22f).sp
                        val qWeight = when (token.fontWeightTier) {
                            "thin" -> FontWeight.Thin
                            "light" -> FontWeight.Light
                            "normal" -> FontWeight.Normal
                            "medium" -> FontWeight.Medium
                            "semibold" -> FontWeight.SemiBold
                            "extrabold" -> FontWeight.ExtraBold
                            else -> FontWeight.Bold
                        }
                        BasicText(
                            text = qText,
                            style = TextStyle(
                                color = previewTint,
                                fontSize = qFontSp,
                                fontWeight = qWeight,
                                shadow = if (!buttonHasPill && !visuals.isInvertActive) LocalPlayerTextShadow.current else null
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                    } else if (token.canonicalId == "super_button") {
                        val isHandDrawn = token.iconVariant == "reticle" || token.iconVariant == "canvas"
                        val tint = if (isSimActive) previewTint else Color.White
                        if (isHandDrawn) {
                            val stroke = when (token.iconWeight?.lowercase()) {
                                "thin" -> 1.4f
                                "light" -> 1.8f
                                "bold" -> 3.2f
                                "fill" -> 3.8f
                                else -> 2.4f
                            }
                            SuperButtonReticleIcon(
                                color = tint,
                                thickness = stroke,
                                iconSize = iconSize
                            )
                        } else {
                            val res = StudioIconVariants.resolveDrawable(token, iconSet)
                            androidx.compose.foundation.Image(
                                painter = painterResource(res),
                                contentDescription = "Super Button",
                                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(tint),
                                modifier = Modifier.size(iconSize)
                            )
                        }
                    } else if (previewDrawable != null) {
                        val iconModifier = if (token.canonicalId == "dropdown_chevron" && isSimActive) {
                            Modifier.requiredSize(iconSize).rotate(180f)
                        } else {
                            Modifier.requiredSize(iconSize)
                        }
                        val hasIconShadow = !buttonHasPill && !visuals.isInvertActive && LocalPlayerIconShadow.current
                        FloatingSilhouetteIcon(
                            painter = painterResource(previewDrawable),
                            contentDescription = null,
                            tint = previewTint,
                            shadowEnabled = hasIconShadow,
                            modifier = iconModifier
                        )
                    } else {
                        BasicText(
                            fallbackText,
                            style = TextStyle(
                                color = previewTint,
                                fontSize = textSp,
                                fontWeight = FontWeight.Bold,
                                shadow = if (!buttonHasPill && !visuals.isInvertActive) LocalPlayerTextShadow.current else null
                            )
                        )
                    }

                    StudioActiveOverlayIndicators(
                        visuals = visuals,
                        pillShape = previewActionPillSpec.shape,
                        containerSizeDp = innerPreviewSizeDp,
                        scaleFactor = scaleFactor
                    )
                }
            }
        }
    }
}
}
}
}

/**
 * Unified Compartment Renderer for Custom Studio Section Live Previews.
 * Resolves Anchored Spacer corridors and Elastic Expander springs identically
 * whether a preview compartment is defined by Stopper walls or the full section width.
 */
@Composable
private fun BoxScope.RenderPreviewCompartmentTokens(
    tokens: List<StudioToken>,
    startX: Dp,
    endX: Dp,
    totalW: Dp,
    scaleFactor: Float,
    config: StudioLayoutConfig,
    isGlass: Boolean,
    itemSpacingDp: Float = 8f,
    isAfterStopper: Boolean = false
) {
    val nonStopperTokens = tokens.filter { it.type != StudioTokenType.STOPPER && it.type != StudioTokenType.RIGID_STOPPER }
    if (nonStopperTokens.isEmpty()) return

    val safeEndX = if (endX.value.isFinite() && endX.value > 0f) endX else (if (totalW.value.isFinite() && totalW.value > 0f) totalW else 360.dp)
    val compWidth = (safeEndX - startX).coerceAtLeast(0.dp)
    if (compWidth <= 0.dp) return

    val fixedAnchorSpacerIdx = nonStopperTokens.indexOfFirst {
        it.type == StudioTokenType.SPACER && it.spacerMode == StudioSpacerMode.FIXED && !it.isAnchorAuto
    }

    if (fixedAnchorSpacerIdx != -1) {
        val spacerToken = nonStopperTokens[fixedAnchorSpacerIdx]
        val virtualW = if (totalW.value.isFinite() && totalW.value > 0f) totalW.value / scaleFactor else 800f
        val leftTokens = nonStopperTokens.take(fixedAnchorSpacerIdx)
        val rightTokens = nonStopperTokens.drop(fixedAnchorSpacerIdx + 1)
        val minLeftSpan = calculateCompartmentMinSpanDp(
            tokens = leftTokens,
            itemSpacingDp = itemSpacingDp,
            isVertical = false,
            isMasterGlass = isGlass,
            totalSpanDp = virtualW
        )
        val minRightSpan = calculateCompartmentMinSpanDp(
            tokens = rightTokens,
            itemSpacingDp = itemSpacingDp,
            isVertical = false,
            isMasterGlass = isGlass,
            totalSpanDp = virtualW
        )
        val (startDpVal, endDpVal) = resolveSpacerCorridor(
            token = spacerToken,
            totalWidthDp = virtualW,
            minStartDp = (startX.value / scaleFactor) + minLeftSpan,
            maxEndDp = (safeEndX.value / scaleFactor) - minRightSpan
        )
        val corridorStartX = (startDpVal * scaleFactor).dp.coerceIn(startX, safeEndX)
        val corridorEndX = (endDpVal * scaleFactor).dp.coerceIn(corridorStartX, safeEndX)

        // Left sub-compartment
        if (corridorStartX > startX && leftTokens.isNotEmpty()) {
            val leftWidth = corridorStartX - startX
            Box(
                modifier = Modifier
                    .offset(x = startX)
                    .width(leftWidth)
                    .align(Alignment.CenterStart),
                contentAlignment = Alignment.CenterStart
            ) {
                RenderPreviewSequentialRow(
                    tokens = leftTokens,
                    availableWidthDp = leftWidth.value,
                    totalW = totalW,
                    scaleFactor = scaleFactor,
                    config = config,
                    isGlass = isGlass,
                    itemSpacingDp = itemSpacingDp,
                    isFlushWithStopper = isAfterStopper
                )
            }
        }

        // Right sub-compartment
        if (safeEndX > corridorEndX && rightTokens.isNotEmpty()) {
            val rightWidth = safeEndX - corridorEndX
            Box(
                modifier = Modifier
                    .offset(x = corridorEndX)
                    .width(rightWidth)
                    .align(Alignment.CenterStart),
                contentAlignment = Alignment.CenterStart
            ) {
                RenderPreviewSequentialRow(
                    tokens = rightTokens,
                    availableWidthDp = rightWidth.value,
                    totalW = totalW,
                    scaleFactor = scaleFactor,
                    config = config,
                    isGlass = isGlass,
                    itemSpacingDp = itemSpacingDp,
                    isFlushWithStopper = false
                )
            }
        }
    } else {
        Box(
            modifier = Modifier
                .offset(x = startX)
                .width(compWidth)
                .align(Alignment.CenterStart),
            contentAlignment = Alignment.CenterStart
        ) {
            RenderPreviewSequentialRow(
                tokens = nonStopperTokens,
                availableWidthDp = compWidth.value,
                totalW = totalW,
                scaleFactor = scaleFactor,
                config = config,
                isGlass = isGlass,
                itemSpacingDp = itemSpacingDp,
                isFlushWithStopper = isAfterStopper
            )
        }
    }
}

/**
 * Sequential Row Engine for Preview Canvas mirroring player physics 1:1.
 */
@Composable
private fun RenderPreviewSequentialRow(
    tokens: List<StudioToken>,
    availableWidthDp: Float,
    totalW: Dp,
    scaleFactor: Float,
    config: StudioLayoutConfig,
    isGlass: Boolean,
    modifier: Modifier = Modifier,
    itemSpacingDp: Float = 8f,
    isFlushWithStopper: Boolean = false
) {
    val nonStopperTokens = tokens.filter { it.type != StudioTokenType.STOPPER && it.type != StudioTokenType.RIGID_STOPPER }
    if (nonStopperTokens.isEmpty()) return

    val virtualTotalWidthDp = totalW.value / scaleFactor
    val virtualAvailableWidthDp = availableWidthDp / scaleFactor
    val compression = resolveSequentialRowCompression(
        tokens = nonStopperTokens,
        availableWidthDp = virtualAvailableWidthDp,
        totalWidthDp = virtualTotalWidthDp,
        itemSpacingDp = itemSpacingDp,
        isMasterGlass = isGlass
    )

    fun getPreviewInterTokenBaseGap(t1: StudioToken, t2: StudioToken): Float {
        val maxD = maxOf(t1.effectiveIconSizeDp(false), t2.effectiveIconSizeDp(false))
        val growth = (maxD - 22f).coerceAtLeast(0f)
        return (itemSpacingDp + growth * 0.15f).coerceAtLeast(itemSpacingDp) * compression.gapScale
    }

    val effectiveTokenScale = scaleFactor

    Row(
        modifier = modifier
            .fillMaxWidth()
            .wrapContentHeight(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        nonStopperTokens.forEachIndexed { index, token ->
            val isFirstTokenFlush = (index == 0 && isFlushWithStopper)
            val itemMod = when {
                token.canonicalId == "seek_bar" || (token.canonicalId == "custom_slider" && token.sliderLengthMode == "flex") -> Modifier.weight(1f)
                token.type == StudioTokenType.SPACER && token.spacerMode == StudioSpacerMode.ELASTIC -> {
                    Modifier.widthIn(min = (token.minElasticWidthDp * scaleFactor).dp).weight(1f, fill = false)
                }
                else -> Modifier
            }

            PreviewTokenItem(
                token = token,
                iconSet = config.iconSet,
                isGlass = isGlass,
                scaleFactor = effectiveTokenScale,
                modifier = itemMod,
                totalDimensionDp = virtualTotalWidthDp,
                isFlushWithStopper = isFirstTokenFlush,
                config = config,
                fixedSpacerScale = compression.fixedSpacerScale
            )

            if (index < nonStopperTokens.size - 1) {
                val nextToken = nonStopperTokens[index + 1]
                if (token.type != StudioTokenType.SPACER && token.type != StudioTokenType.SEPARATOR && nextToken.type != StudioTokenType.SPACER && nextToken.type != StudioTokenType.SEPARATOR) {
                    val bGap = (getPreviewInterTokenBaseGap(token, nextToken) * scaleFactor).dp
                    Spacer(Modifier.width(bGap))
                }
            }
        }
    }
}

/**
 * Vertical Compartment Renderer for Preview Canvas.
 */
@Composable
private fun BoxScope.RenderPreviewVerticalCompartmentTokens(
    tokens: List<StudioToken>,
    startY: Dp,
    endY: Dp,
    totalH: Dp,
    scaleFactor: Float,
    config: StudioLayoutConfig,
    isGlass: Boolean,
    itemSpacingDp: Float = 8f
) {
    val nonStopperTokens = tokens.filter { it.type != StudioTokenType.STOPPER && it.type != StudioTokenType.RIGID_STOPPER }
    if (nonStopperTokens.isEmpty()) return

    val safeEndY = if (endY.value.isFinite() && endY.value > 0f) endY else (if (totalH.value.isFinite() && totalH.value > 0f) totalH else 360.dp)
    val compHeight = (safeEndY - startY).coerceAtLeast(0.dp)
    if (compHeight <= 0.dp) return

    val fixedAnchorSpacerIdx = nonStopperTokens.indexOfFirst {
        it.type == StudioTokenType.SPACER && it.spacerMode == StudioSpacerMode.FIXED && !it.isAnchorAuto
    }

    if (fixedAnchorSpacerIdx != -1) {
        val spacerToken = nonStopperTokens[fixedAnchorSpacerIdx]
        val virtualH = if (totalH.value.isFinite() && totalH.value > 0f) totalH.value / scaleFactor else 800f
        val topTokens = nonStopperTokens.take(fixedAnchorSpacerIdx)
        val bottomTokens = nonStopperTokens.drop(fixedAnchorSpacerIdx + 1)
        val minTopSpan = calculateCompartmentMinSpanDp(
            tokens = topTokens,
            itemSpacingDp = itemSpacingDp,
            isVertical = true,
            isMasterGlass = isGlass,
            totalSpanDp = virtualH
        )
        val minBottomSpan = calculateCompartmentMinSpanDp(
            tokens = bottomTokens,
            itemSpacingDp = itemSpacingDp,
            isVertical = true,
            isMasterGlass = isGlass,
            totalSpanDp = virtualH
        )
        val (startDpVal, endDpVal) = resolveSpacerCorridor(
            token = spacerToken,
            totalWidthDp = virtualH,
            minStartDp = (startY.value / scaleFactor) + minTopSpan,
            maxEndDp = (safeEndY.value / scaleFactor) - minBottomSpan
        )
        val corridorStartY = (startDpVal * scaleFactor).dp.coerceIn(startY, safeEndY)
        val corridorEndY = (endDpVal * scaleFactor).dp.coerceIn(corridorStartY, safeEndY)

        // Top sub-compartment
        if (corridorStartY > startY && topTokens.isNotEmpty()) {
            val topHeight = corridorStartY - startY
            Box(
                modifier = Modifier
                    .offset(y = startY)
                    .height(topHeight)
                    .wrapContentWidth()
                    .align(Alignment.TopCenter),
                contentAlignment = Alignment.TopCenter
            ) {
                RenderPreviewSequentialColumn(
                    tokens = topTokens,
                    availableHeightDp = topHeight.value,
                    totalH = totalH,
                    scaleFactor = scaleFactor,
                    config = config,
                    isGlass = isGlass,
                    itemSpacingDp = itemSpacingDp
                )
            }
        }

        // Bottom sub-compartment
        if (safeEndY > corridorEndY && bottomTokens.isNotEmpty()) {
            val bottomHeight = safeEndY - corridorEndY
            Box(
                modifier = Modifier
                    .offset(y = corridorEndY)
                    .height(bottomHeight)
                    .wrapContentWidth()
                    .align(Alignment.TopCenter),
                contentAlignment = Alignment.TopCenter
            ) {
                RenderPreviewSequentialColumn(
                    tokens = bottomTokens,
                    availableHeightDp = bottomHeight.value,
                    totalH = totalH,
                    scaleFactor = scaleFactor,
                    config = config,
                    isGlass = isGlass,
                    itemSpacingDp = itemSpacingDp
                )
            }
        }
    } else {
        Box(
            modifier = Modifier
                .offset(y = startY)
                .height(compHeight)
                .wrapContentWidth()
                .align(Alignment.TopCenter),
            contentAlignment = Alignment.TopCenter
        ) {
            RenderPreviewSequentialColumn(
                tokens = nonStopperTokens,
                availableHeightDp = compHeight.value,
                totalH = totalH,
                scaleFactor = scaleFactor,
                config = config,
                isGlass = isGlass,
                itemSpacingDp = itemSpacingDp
            )
        }
    }
}

/**
 * Sequential Column Engine for Preview Canvas vertical sections.
 */
@Composable
private fun RenderPreviewSequentialColumn(
    tokens: List<StudioToken>,
    availableHeightDp: Float,
    totalH: Dp,
    scaleFactor: Float,
    config: StudioLayoutConfig,
    isGlass: Boolean,
    modifier: Modifier = Modifier,
    itemSpacingDp: Float = 8f
) {
    val nonStopperTokens = tokens.filter { it.type != StudioTokenType.STOPPER && it.type != StudioTokenType.RIGID_STOPPER }
    if (nonStopperTokens.isEmpty()) return

    val virtualTotalHeightDp = totalH.value / scaleFactor

    fun getPreviewInterTokenBaseGapVertical(t1: StudioToken, t2: StudioToken): Float {
        val maxD = maxOf(t1.effectiveIconSizeDp(false), t2.effectiveIconSizeDp(false))
        val growth = (maxD - 22f).coerceAtLeast(0f)
        return (itemSpacingDp + growth * 0.15f).coerceAtLeast(itemSpacingDp)
    }

    val effectiveTokenScale = scaleFactor

    Column(
        modifier = modifier
            .fillMaxHeight()
            .wrapContentWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        nonStopperTokens.forEachIndexed { index, token ->
            val itemMod = when {
                token.type == StudioTokenType.SPACER && token.spacerMode == StudioSpacerMode.ELASTIC -> {
                    Modifier.heightIn(min = (token.minElasticWidthDp * scaleFactor).dp).weight(1f, fill = false)
                }
                else -> Modifier
            }

            PreviewTokenItem(
                token = token,
                iconSet = config.iconSet,
                isGlass = isGlass,
                scaleFactor = effectiveTokenScale,
                isVertical = true,
                modifier = itemMod,
                totalDimensionDp = virtualTotalHeightDp,
                config = config
            )

            if (index < nonStopperTokens.size - 1) {
                val nextToken = nonStopperTokens[index + 1]
                if (token.type != StudioTokenType.SPACER && nextToken.type != StudioTokenType.SPACER) {
                    val bGap = (getPreviewInterTokenBaseGapVertical(token, nextToken) * scaleFactor).dp
                    Spacer(Modifier.height(bGap))
                }
            }
        }
    }
}

@Suppress("UnusedPrivateMember")
@Composable
private fun StudioDropdownToolPreviewItem(
    toolId: String,
    hasPill: Boolean,
    discSize: Dp,
    iconSize: Dp,
    scaleFactor: Float,
    iconSet: String = StudioIconSet.FREEDOM,
    spec: PillSpec? = null
) {
    val resId = if (toolId in setOf("speed", "hw_decoder")) null else {
        StudioIconVariants.resolveDrawable(StudioToken(toolId), iconSet)
    }
    val label = when (toolId) {
        "speed" -> "1x"
        "hw_decoder" -> "HW"
        else -> null
    }

    val fallbackSpec = PillRecipe.iosAvPlayer().copy(
        heightDp = discSize.value,
        widthDp = discSize.value,
        paddingHDp = 0f,
        paddingVDp = 0f,
        shape = PillShape.CIRCLE,
        cornerRadiusDp = discSize.value / 2f
    )
    val effectiveSpec = spec ?: fallbackSpec

    Box(
        modifier = Modifier.size(discSize),
        contentAlignment = Alignment.Center
    ) {
        FreedomPill(
            spec = effectiveSpec,
            hasPill = hasPill
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                if (resId != null) {
                    androidx.compose.foundation.Image(
                        painter = painterResource(resId),
                        contentDescription = null,
                        colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color.White.copy(alpha = 0.85f)),
                        modifier = Modifier.size(iconSize)
                    )
                } else if (label != null) {
                    BasicText(
                        label,
                        style = TextStyle(
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = (5.5f * scaleFactor).coerceAtLeast(4.5f).sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }

        // Active indicator red dot on top-right for visual preview demonstration
        if (toolId == "loop" || toolId == "subtitles") {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size((3.5f * scaleFactor).coerceAtLeast(2.5f).dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFF5252))
            )
        }
    }
}



