package com.freedom.player.core.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.data.StudioScrim
import com.freedom.player.core.data.resolveHeightDp
import com.freedom.player.core.ui.components.touchTarget
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Bottom Inspector Sheet for tuning Top Scrim, Bottom Scrim, and YouTube Coordinated Scrim.
 * Pinned at the bottom half of the screen, keeping the live 16:9 preview canvas visible above.
 * 
 * Adheres strictly to DESIGN.md and AGENTS.md:
 * - Quiet Luxury Darkroom Palette (Surface 1..4, 1dp Hairlines, OLED Pure Black, Electric Cyan)
 * - 48dp minimum physical hitbox guarantee across all touch targets
 * - 2x2 grid for preset chips preventing mobile width button crowding & text wrapping
 * - Dual metric readout: Viewport % primary + live device dp secondary badge
 * - Zero emoji in production controls
 */
@Composable
internal fun StudioScrimInspectorSheet(
    scrim: StudioScrim,
    onUpdateScrim: (StudioScrim) -> Unit,
    onDeleteScrim: () -> Unit,
    onResetDefaults: () -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val geometry = rememberStudioDeviceGeometry()
    val physicalLandscapeHeight = geometry.physicalHeightDp.coerceAtLeast(320f)
    val physicalLandscapeWidth = geometry.physicalWidthDp.coerceAtLeast(600f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.50f))
            .clickable { onDismiss() },
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.70f)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(StudioDesignTokens.Surface1)
                .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.BorderHairline, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .clickable(enabled = false) {}
                .padding(horizontal = 18.dp, vertical = 14.dp)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Sheet Pull Handle Indicator
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(StudioDesignTokens.HairlineStrong)
                )
            }

            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    val titleText = when (scrim.id) {
                        "scrim_youtube" -> "YOUTUBE 1:1 SCRIM"
                        "scrim_top" -> "TOP SCRIM"
                        else -> if (scrim.yPercent <= 0.25f) "TOP SCRIM" else "BOTTOM SCRIM"
                    }
                    val badgeText = if (scrim.id == "scrim_youtube") "Dual Coordinated" else "Atmosphere"

                    BasicText(
                        titleText,
                        style = TextStyle(
                            color = StudioDesignTokens.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(StudioDesignTokens.AccentPrimary.copy(alpha = 0.15f))
                            .border(1.dp, StudioDesignTokens.AccentPrimary.copy(alpha = 0.30f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        BasicText(
                            badgeText,
                            style = TextStyle(
                                color = StudioDesignTokens.AccentPrimary,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            maxLines = 1
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Reset Button (48dp touch target, clean typography)
                    Box(
                        modifier = Modifier
                            .touchTarget(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(StudioDesignTokens.Surface2)
                            .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.BorderHairline, RoundedCornerShape(8.dp))
                            .clickable {
                                onResetDefaults()
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            "Reset",
                            style = TextStyle(
                                color = StudioDesignTokens.InkMuted,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }

                    // Close Button (48dp touch target)
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .touchTarget(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(CircleShape)
                            .background(StudioDesignTokens.Surface2)
                            .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.BorderHairline, CircleShape)
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            "✕",
                            style = TextStyle(
                                color = StudioDesignTokens.TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }

            if (scrim.id == "scrim_youtube") {
                StudioYouTubeScrimInspectorContent(
                    scrim = scrim,
                    physicalLandscapeHeight = physicalLandscapeHeight,
                    onUpdateScrim = onUpdateScrim,
                    onDeleteScrim = onDeleteScrim,
                    onDismiss = onDismiss,
                    haptic = haptic
                )
            } else {
                // ================= 1. COVERAGE REACH / VERTICAL HEIGHT =================
                val currentPercent = scrim.heightPercent
                    ?: ((scrim.heightDp / physicalLandscapeHeight) * 100f).coerceIn(10f, 65f)
                val resolvedDp = (physicalLandscapeHeight * (currentPercent / 100f)).roundToInt()

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(StudioDesignTokens.Surface2)
                        .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.BorderHairline, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicText(
                            "Coverage Reach",
                            style = TextStyle(
                                color = StudioDesignTokens.TextPrimary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Normalized % Badge
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(StudioDesignTokens.AccentPrimary.copy(alpha = 0.15f))
                                    .border(1.dp, StudioDesignTokens.AccentPrimary.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 7.dp, vertical = 2.5.dp)
                            ) {
                                val pctText = if (currentPercent % 1f == 0f) "${currentPercent.toInt()}%" else String.format(java.util.Locale.US, "%.1f%%", currentPercent)
                                BasicText(
                                    pctText,
                                    style = TextStyle(
                                        color = StudioDesignTokens.AccentPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }

                            // Live Device DP Readout
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(StudioDesignTokens.Surface3)
                                    .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.BorderHairline, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 7.dp, vertical = 2.5.dp)
                            ) {
                                BasicText(
                                    "~$resolvedDp dp on device",
                                    style = TextStyle(
                                        color = StudioDesignTokens.InkMuted,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                            }
                        }
                    }

                    // 2x2 Grid of Quick Presets (Anti-Crowding Architecture)
                    val standardPresets = listOf(
                        18f to "18% Compact",
                        24f to "24% Standard",
                        32f to "32% Deep",
                        45f to "45% Atmosphere"
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Row 1 (Compact & Standard)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            standardPresets.take(2).forEach { (pct, label) ->
                                val isSelected = abs(currentPercent - pct) < 2.5f
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .touchTarget(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                                        .border(1.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.BorderHairline, RoundedCornerShape(8.dp))
                                        .clickable {
                                            val newH = physicalLandscapeHeight * (pct / 100f)
                                            onUpdateScrim(scrim.copy(heightPercent = pct, heightDp = newH))
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        label,
                                        style = TextStyle(
                                            color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.TextSecondary,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Row 2 (Deep & Atmosphere)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            standardPresets.drop(2).forEach { (pct, label) ->
                                val isSelected = abs(currentPercent - pct) < 2.5f
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .touchTarget(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                                        .border(1.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.BorderHairline, RoundedCornerShape(8.dp))
                                        .clickable {
                                            val newH = physicalLandscapeHeight * (pct / 100f)
                                            onUpdateScrim(scrim.copy(heightPercent = pct, heightDp = newH))
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        label,
                                        style = TextStyle(
                                            color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.TextSecondary,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Stepper & Continuous Scrub Track (10% .. 65%)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Minus Button (1dp step on short press)
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .touchTarget(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(CircleShape)
                                .background(StudioDesignTokens.Surface3)
                                .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.BorderHairline, CircleShape)
                                .clickable {
                                    val minDp = (physicalLandscapeHeight * 0.10f).roundToInt()
                                    val maxDp = (physicalLandscapeHeight * 0.65f).roundToInt()
                                    val nextDp = (resolvedDp - 1).coerceIn(minDp, maxDp)
                                    val nextPct = (nextDp.toFloat() / physicalLandscapeHeight) * 100f
                                    onUpdateScrim(scrim.copy(heightPercent = nextPct, heightDp = nextDp.toFloat()))
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText("−", style = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold))
                        }

                        var reachTrackWidthPx by remember { mutableStateOf(1f) }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(28.dp)
                                .onGloballyPositioned { reachTrackWidthPx = it.size.width.toFloat().coerceAtLeast(1f) }
                                .pointerInput(currentPercent) {
                                    detectHorizontalDragGestures { change, _ ->
                                        val frac = (change.position.x / reachTrackWidthPx).coerceIn(0f, 1f)
                                        val newPct = (10f + frac * (65f - 10f)).coerceIn(10f, 65f)
                                        val newH = physicalLandscapeHeight * (newPct / 100f)
                                        onUpdateScrim(scrim.copy(heightPercent = newPct, heightDp = newH))
                                    }
                                },
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(StudioDesignTokens.Surface4)
                            )
                            val frac = ((currentPercent - 10f) / (65f - 10f)).coerceIn(0.02f, 1f)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(frac)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(StudioDesignTokens.AccentPrimary)
                            )
                        }

                        // Plus Button (1dp step on short press)
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .touchTarget(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(CircleShape)
                                .background(StudioDesignTokens.Surface3)
                                .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.BorderHairline, CircleShape)
                                .clickable {
                                    val minDp = (physicalLandscapeHeight * 0.10f).roundToInt()
                                    val maxDp = (physicalLandscapeHeight * 0.65f).roundToInt()
                                    val nextDp = (resolvedDp + 1).coerceIn(minDp, maxDp)
                                    val nextPct = (nextDp.toFloat() / physicalLandscapeHeight) * 100f
                                    onUpdateScrim(scrim.copy(heightPercent = nextPct, heightDp = nextDp.toFloat()))
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText("+", style = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold))
                        }
                    }
                }

                // ================= 2. HORIZONTAL SPAN (Width & Alignment) =================
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(StudioDesignTokens.Surface2)
                        .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.BorderHairline, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val isFullWidth = scrim.widthPercent >= 99.5f
                    val resolvedWidthDp = (physicalLandscapeWidth * (scrim.widthPercent / 100f)).roundToInt()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicText(
                            "Horizontal Span",
                            style = TextStyle(color = StudioDesignTokens.TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        )
                        if (isFullWidth) {
                            BasicText(
                                "Full Edge-to-Edge",
                                style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                // Normalized % Badge
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(StudioDesignTokens.AccentPrimary.copy(alpha = 0.15f))
                                        .border(1.dp, StudioDesignTokens.AccentPrimary.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 7.dp, vertical = 2.5.dp)
                                ) {
                                    val pctText = if (scrim.widthPercent % 1f == 0f) "${scrim.widthPercent.toInt()}%" else String.format(java.util.Locale.US, "%.1f%%", scrim.widthPercent)
                                    BasicText(
                                        pctText,
                                        style = TextStyle(
                                            color = StudioDesignTokens.AccentPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }

                                // Live Device DP Readout
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(StudioDesignTokens.Surface3)
                                        .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.BorderHairline, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 7.dp, vertical = 2.5.dp)
                                ) {
                                    BasicText(
                                        "~$resolvedWidthDp dp on device",
                                        style = TextStyle(
                                            color = StudioDesignTokens.InkMuted,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .touchTarget(minHeight = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isFullWidth) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                                .border(1.dp, if (isFullWidth) StudioDesignTokens.AccentPrimary else StudioDesignTokens.BorderHairline, RoundedCornerShape(8.dp))
                            .clickable {
                                onUpdateScrim(scrim.copy(widthPercent = 100f, xPercent = 0.5f))
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            "Full Width",
                            style = TextStyle(color = if (isFullWidth) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkMuted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .touchTarget(minHeight = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (!isFullWidth) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                            .border(1.dp, if (!isFullWidth) StudioDesignTokens.AccentPrimary else StudioDesignTokens.BorderHairline, RoundedCornerShape(8.dp))
                            .clickable {
                                if (isFullWidth) onUpdateScrim(scrim.copy(widthPercent = 80f))
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            "Custom Width",
                            style = TextStyle(color = if (!isFullWidth) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkMuted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                }

                if (!isFullWidth) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .touchTarget(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(CircleShape)
                                .background(StudioDesignTokens.Surface3)
                                .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.BorderHairline, CircleShape)
                                .clickable {
                                    val minWidthDp = (physicalLandscapeWidth * 0.20f).roundToInt()
                                    val maxWidthDp = physicalLandscapeWidth.roundToInt()
                                    val nextWidthDp = (resolvedWidthDp - 1).coerceIn(minWidthDp, maxWidthDp)
                                    val nextPct = (nextWidthDp.toFloat() / physicalLandscapeWidth) * 100f
                                    onUpdateScrim(scrim.copy(widthPercent = nextPct))
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText("−", style = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold))
                        }

                        var widthTrackPx by remember { mutableStateOf(1f) }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(24.dp)
                                .onGloballyPositioned { widthTrackPx = it.size.width.toFloat().coerceAtLeast(1f) }
                                .pointerInput(scrim.widthPercent) {
                                    detectHorizontalDragGestures { change, _ ->
                                        val frac = (change.position.x / widthTrackPx).coerceIn(0f, 1f)
                                        val newW = (20f + frac * 80f).coerceIn(20f, 100f)
                                        onUpdateScrim(scrim.copy(widthPercent = newW))
                                    }
                                },
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(StudioDesignTokens.Surface4)
                            )
                            val frac = ((scrim.widthPercent - 20f) / 80f).coerceIn(0.02f, 1f)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(frac)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(StudioDesignTokens.AccentPrimary)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .touchTarget(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(CircleShape)
                                .background(StudioDesignTokens.Surface3)
                                .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.BorderHairline, CircleShape)
                                .clickable {
                                    val minWidthDp = (physicalLandscapeWidth * 0.20f).roundToInt()
                                    val maxWidthDp = physicalLandscapeWidth.roundToInt()
                                    val nextWidthDp = (resolvedWidthDp + 1).coerceIn(minWidthDp, maxWidthDp)
                                    val nextPct = (nextWidthDp.toFloat() / physicalLandscapeWidth) * 100f
                                    onUpdateScrim(scrim.copy(widthPercent = nextPct))
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText("+", style = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold))
                        }
                    }

                        // Alignment Selector
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                0.0f to "Left",
                                0.5f to "Center",
                                1.0f to "Right"
                            ).forEach { (bias, label) ->
                                val isAlign = abs(scrim.xPercent - bias) < 0.1f
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .touchTarget(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isAlign) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Surface3)
                                        .clickable { onUpdateScrim(scrim.copy(xPercent = bias)) }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        label,
                                        style = TextStyle(color = if (isAlign) StudioDesignTokens.OnAccentPrimary else StudioDesignTokens.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    )
                                }
                            }
                        }
                    }
                }

                // ================= 3. FADE STYLE (MPV DIFFUSION) =================
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(StudioDesignTokens.Surface2)
                        .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.BorderHairline, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BasicText("Fade Style", style = TextStyle(color = StudioDesignTokens.TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "uniform" to "Uniform (Flat)",
                            "feathered" to "Feathered (MPV)",
                            "linear" to "Linear"
                        ).forEach { (mode, label) ->
                            val isMode = scrim.diffusion == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .touchTarget(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isMode) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                                    .border(1.dp, if (isMode) StudioDesignTokens.AccentPrimary else StudioDesignTokens.BorderHairline, RoundedCornerShape(8.dp))
                                    .clickable { onUpdateScrim(scrim.copy(diffusion = mode)) }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(
                                    label,
                                    style = TextStyle(
                                        color = if (isMode) StudioDesignTokens.AccentPrimary else StudioDesignTokens.TextSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = if (isMode) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Micro gradient preview stripe
                    val microBrush = when (scrim.diffusion) {
                        "uniform" -> Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.8f), Color.White.copy(alpha = 0.8f)))
                        "linear" -> Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.8f), Color.Transparent))
                        else -> Brush.horizontalGradient(
                            0.0f to Color.White.copy(alpha = 0.8f),
                            0.30f to Color.White.copy(alpha = 0.7f),
                            0.65f to Color.White.copy(alpha = 0.35f),
                            1.0f to Color.Transparent
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(microBrush)
                    )
                }

                // ================= 4. OPACITY & COLOR TINT =================
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(StudioDesignTokens.Surface2)
                        .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.BorderHairline, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val currentOpacityPct = (scrim.opacity * 100f).roundToInt()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicText("Opacity", style = TextStyle(color = StudioDesignTokens.TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold))
                        BasicText("$currentOpacityPct%", style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .touchTarget(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(CircleShape)
                                .background(StudioDesignTokens.Surface3)
                                .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.BorderHairline, CircleShape)
                                .clickable {
                                    val nextPct = (currentOpacityPct - 1).coerceIn(5, 100)
                                    onUpdateScrim(scrim.copy(opacity = nextPct / 100f))
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText("−", style = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold))
                        }

                        var opTrackWidthPx by remember { mutableStateOf(1f) }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(28.dp)
                                .onGloballyPositioned { opTrackWidthPx = it.size.width.toFloat().coerceAtLeast(1f) }
                                .pointerInput(scrim.opacity) {
                                    detectHorizontalDragGestures { change, _ ->
                                        val frac = (change.position.x / opTrackWidthPx).coerceIn(0.05f, 1f)
                                        val rounded = (frac * 100f).roundToInt() / 100f
                                        onUpdateScrim(scrim.copy(opacity = rounded))
                                    }
                                },
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(StudioDesignTokens.Surface4)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(scrim.opacity.coerceIn(0.05f, 1f))
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(StudioDesignTokens.AccentPrimary)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .touchTarget(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(CircleShape)
                                .background(StudioDesignTokens.Surface3)
                                .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.BorderHairline, CircleShape)
                                .clickable {
                                    val nextPct = (currentOpacityPct + 1).coerceIn(5, 100)
                                    onUpdateScrim(scrim.copy(opacity = nextPct / 100f))
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText("+", style = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold))
                        }
                    }

                    // Base Color Presets
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            "#000000" to "Pure Black",
                            "#0A0F1D" to "Deep Navy",
                            "#1A1A1A" to "Charcoal"
                        ).forEach { (hex, label) ->
                            val isSelected = scrim.colorHex.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .touchTarget(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                                    .border(1.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.BorderHairline, RoundedCornerShape(8.dp))
                                    .clickable { onUpdateScrim(scrim.copy(colorHex = hex)) }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(
                                    label,
                                    style = TextStyle(color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.TextSecondary, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                                )
                            }
                        }
                    }
                }

                // ================= 5. FOOTER ACTIONS =================
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Delete Scrim (Zero Emojis, 48dp height)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioDesignTokens.AccentDanger.copy(alpha = 0.15f))
                            .border(1.dp, StudioDesignTokens.AccentDanger.copy(alpha = 0.50f), RoundedCornerShape(10.dp))
                            .clickable {
                                onDeleteScrim()
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            "Delete Scrim",
                            style = TextStyle(color = StudioDesignTokens.AccentDanger, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        )
                    }

                    // Done
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioDesignTokens.AccentPrimary)
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            "Done",
                            style = TextStyle(color = StudioDesignTokens.OnAccentPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}


/**
 * Dedicated Inspector Content for YouTube Scrim (1:1 Coordinated Dual Atmosphere).
 */
@Composable
internal fun StudioYouTubeScrimInspectorContent(
    scrim: StudioScrim,
    physicalLandscapeHeight: Float,
    onUpdateScrim: (StudioScrim) -> Unit,
    onDeleteScrim: () -> Unit,
    onDismiss: () -> Unit,
    haptic: androidx.compose.ui.hapticfeedback.HapticFeedback
) {
    // 1. INFO CARD
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(StudioDesignTokens.Surface2)
            .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.AccentPrimary.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(StudioDesignTokens.AccentPrimary)
            )
            BasicText(
                "1:1 Official YouTube Overlays Architecture",
                style = TextStyle(color = StudioDesignTokens.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            )
        }
        BasicText(
            "Full-frame translucent atmosphere dim (35% black) + dual coordinated soft gradient ramps (#A0000000 to #10000000 at 80%). Automatically proportional to screen height.",
            style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp, lineHeight = 15.sp)
        )
    }

    // 2. MASTER INTENSITY (OPACITY)
    val currentOpacityPct = (scrim.opacity * 100f).roundToInt()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(StudioDesignTokens.Surface2)
            .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.BorderHairline, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                "Master Atmosphere Intensity",
                style = TextStyle(color = StudioDesignTokens.TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            )
            BasicText(
                "$currentOpacityPct%",
                style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .touchTarget(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(CircleShape)
                    .background(StudioDesignTokens.Surface3)
                    .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.BorderHairline, CircleShape)
                    .clickable {
                        val nextPct = (currentOpacityPct - 1).coerceIn(5, 100)
                        onUpdateScrim(scrim.copy(opacity = nextPct / 100f))
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                contentAlignment = Alignment.Center
            ) {
                BasicText("−", style = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold))
            }

            var opTrackWidthPx by remember { mutableStateOf(1f) }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
                    .onGloballyPositioned { opTrackWidthPx = it.size.width.toFloat().coerceAtLeast(1f) }
                    .pointerInput(scrim.opacity) {
                        detectHorizontalDragGestures { change, _ ->
                            val frac = (change.position.x / opTrackWidthPx).coerceIn(0.05f, 1f)
                            val rounded = (frac * 100f).roundToInt() / 100f
                            onUpdateScrim(scrim.copy(opacity = rounded))
                        }
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(StudioDesignTokens.Surface4)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(scrim.opacity.coerceIn(0.05f, 1f))
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(StudioDesignTokens.AccentPrimary)
                )
            }

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .touchTarget(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(CircleShape)
                    .background(StudioDesignTokens.Surface3)
                    .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.BorderHairline, CircleShape)
                    .clickable {
                        val nextPct = (currentOpacityPct + 1).coerceIn(5, 100)
                        onUpdateScrim(scrim.copy(opacity = nextPct / 100f))
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                contentAlignment = Alignment.Center
            ) {
                BasicText("+", style = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold))
            }
        }
    }

    // 3. COVERAGE REACH
    val currentPercent = scrim.heightPercent
        ?: ((scrim.heightDp / physicalLandscapeHeight) * 100f).coerceIn(20f, 75f)
    val resolvedDp = (physicalLandscapeHeight * (currentPercent / 100f)).roundToInt()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(StudioDesignTokens.Surface2)
            .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.BorderHairline, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                "Coverage Reach",
                style = TextStyle(color = StudioDesignTokens.TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Normalized % Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(StudioDesignTokens.AccentPrimary.copy(alpha = 0.15f))
                        .border(1.dp, StudioDesignTokens.AccentPrimary.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 2.5.dp)
                ) {
                    val pctText = if (currentPercent % 1f == 0f) "${currentPercent.toInt()}%" else String.format(java.util.Locale.US, "%.1f%%", currentPercent)
                    BasicText(
                        pctText,
                        style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    )
                }

                // Live Device DP Readout
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(StudioDesignTokens.Surface3)
                        .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.BorderHairline, RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 2.5.dp)
                ) {
                    BasicText(
                        "~$resolvedDp dp on device",
                        style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
                    )
                }
            }
        }

        // 2x2 Grid of YouTube Presets (Anti-Crowding Architecture)
        val youtubePresets = listOf(
            35f to "35% Subtle",
            46f to "46% YouTube 1:1",
            55f to "55% Deep",
            65f to "65% Immersive"
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Row 1
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                youtubePresets.take(2).forEach { (pct, label) ->
                    val isSelected = abs(currentPercent - pct) < 2.5f
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .touchTarget(minHeight = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                            .border(1.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.BorderHairline, RoundedCornerShape(8.dp))
                            .clickable {
                                val newH = physicalLandscapeHeight * (pct / 100f)
                                onUpdateScrim(scrim.copy(heightPercent = pct, heightDp = newH))
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            label,
                            style = TextStyle(
                                color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.TextSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Row 2
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                youtubePresets.drop(2).forEach { (pct, label) ->
                    val isSelected = abs(currentPercent - pct) < 2.5f
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .touchTarget(minHeight = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                            .border(1.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.BorderHairline, RoundedCornerShape(8.dp))
                            .clickable {
                                val newH = physicalLandscapeHeight * (pct / 100f)
                                onUpdateScrim(scrim.copy(heightPercent = pct, heightDp = newH))
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            label,
                            style = TextStyle(
                                color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.TextSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Slider for fine tuning (25% .. 75%)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .touchTarget(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(CircleShape)
                    .background(StudioDesignTokens.Surface3)
                    .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.BorderHairline, CircleShape)
                    .clickable {
                        val minDp = (physicalLandscapeHeight * 0.25f).roundToInt()
                        val maxDp = (physicalLandscapeHeight * 0.75f).roundToInt()
                        val nextDp = (resolvedDp - 1).coerceIn(minDp, maxDp)
                        val nextPct = (nextDp.toFloat() / physicalLandscapeHeight) * 100f
                        onUpdateScrim(scrim.copy(heightPercent = nextPct, heightDp = nextDp.toFloat()))
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                contentAlignment = Alignment.Center
            ) {
                BasicText("−", style = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold))
            }

            var reachTrackWidthPx by remember { mutableStateOf(1f) }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
                    .onGloballyPositioned { reachTrackWidthPx = it.size.width.toFloat().coerceAtLeast(1f) }
                    .pointerInput(currentPercent) {
                        detectHorizontalDragGestures { change, _ ->
                            val frac = (change.position.x / reachTrackWidthPx).coerceIn(0f, 1f)
                            val newPct = (25f + frac * (75f - 25f)).coerceIn(25f, 75f)
                            val newH = physicalLandscapeHeight * (newPct / 100f)
                            onUpdateScrim(scrim.copy(heightPercent = newPct, heightDp = newH))
                        }
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(StudioDesignTokens.Surface4)
                )
                val frac = ((currentPercent - 25f) / (75f - 25f)).coerceIn(0.02f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth(frac)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(StudioDesignTokens.AccentPrimary)
                )
            }

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .touchTarget(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(CircleShape)
                    .background(StudioDesignTokens.Surface3)
                    .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.BorderHairline, CircleShape)
                    .clickable {
                        val minDp = (physicalLandscapeHeight * 0.25f).roundToInt()
                        val maxDp = (physicalLandscapeHeight * 0.75f).roundToInt()
                        val nextDp = (resolvedDp + 1).coerceIn(minDp, maxDp)
                        val nextPct = (nextDp.toFloat() / physicalLandscapeHeight) * 100f
                        onUpdateScrim(scrim.copy(heightPercent = nextPct, heightDp = nextDp.toFloat()))
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                contentAlignment = Alignment.Center
            ) {
                BasicText("+", style = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold))
            }
        }
    }

    // 4. COLOR TINT
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(StudioDesignTokens.Surface2)
            .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.BorderHairline, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        BasicText(
            "Atmosphere Tint",
            style = TextStyle(color = StudioDesignTokens.TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                "#000000" to "Pure Black",
                "#0A0F1D" to "Deep Navy",
                "#1A1A1A" to "Charcoal"
            ).forEach { (hex, label) ->
                val isSelected = scrim.colorHex.equals(hex, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .touchTarget(minHeight = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                        .border(1.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.BorderHairline, RoundedCornerShape(8.dp))
                        .clickable { onUpdateScrim(scrim.copy(colorHex = hex)) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        label,
                        style = TextStyle(color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.TextSecondary, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }

    // 5. FOOTER ACTIONS
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Delete Scrim (Zero Emojis, 48dp height)
        Box(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(StudioDesignTokens.AccentDanger.copy(alpha = 0.15f))
                .border(1.dp, StudioDesignTokens.AccentDanger.copy(alpha = 0.50f), RoundedCornerShape(10.dp))
                .clickable {
                    onDeleteScrim()
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                },
            contentAlignment = Alignment.Center
        ) {
            BasicText(
                "Delete Scrim",
                style = TextStyle(color = StudioDesignTokens.AccentDanger, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            )
        }

        // Done
        Box(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(StudioDesignTokens.AccentPrimary)
                .clickable { onDismiss() },
            contentAlignment = Alignment.Center
        ) {
            BasicText(
                "Done",
                style = TextStyle(color = StudioDesignTokens.OnAccentPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            )
        }
    }
}
