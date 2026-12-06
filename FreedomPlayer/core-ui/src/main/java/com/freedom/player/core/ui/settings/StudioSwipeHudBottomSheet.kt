package com.freedom.player.core.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.freedom.player.core.ui.components.SwipeOverlayStyles

/**
 * Dedicated Atmosphere token sheet for Volume & Brightness Swipe HUD.
 * Two-way synced with main Settings (AppSettings.swipeOverlayStyle & swipeOverlayContainerMode).
 */
@Composable
fun StudioSwipeHudBottomSheet(
    currentStyle: String,
    currentContainerMode: String,
    onSelectStyle: (String) -> Unit,
    onSelectContainerMode: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current

    val styleOptions = listOf(
        Triple(SwipeOverlayStyles.VERTICAL_DEFAULT, "Vertical Bar (Default)", "Freedom classic edge bar with center OSD pill"),
        Triple(SwipeOverlayStyles.VERTICAL_MINIMAL, "Vertical Minimal Capsule", "NextPlayer-style standing edge capsule with 8dp bar"),
        Triple(SwipeOverlayStyles.MORPHE_VERTICAL, "YouTube Morphe Vertical", "Edge vertical pill with 3dp needle & tiered icons"),
        Triple(SwipeOverlayStyles.IOS_PILL, "iOS Control Center Liquid Pill", "Wide squircle with bottom-up liquid fill & icon"),
        Triple(SwipeOverlayStyles.M3_WAVY, "Flow Vertical (M3 Wavy)", "56dp vertical HUD with 168dp M3 wavy track & bottom icon"),
        Triple(SwipeOverlayStyles.CIRCULAR, "Circular Ring Gauge", "Centered circular ring gauge with embedded icon"),
        Triple(SwipeOverlayStyles.VERTICAL_MONOCHROME, "Vertical Monochrome", "Frameless minimal vertical bar in dull white")
    )

    val containerOptions = listOf(
        Triple("default", "Default", "Style's native card/pill"),
        Triple("studio_pill", "Studio Pill", "Matches Master Pill theme"),
        Triple("frameless", "Frameless", "No pill background")
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(StudioDesignTokens.ScrimModalDim)
                .clickable { onDismiss() },
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.90f)
                    .heightIn(max = 560.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(StudioDesignTokens.Surface1)
                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(20.dp))
                    .clickable(enabled = false) {}
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        BasicText(
                            text = "Volume & Brightness HUD",
                            style = TextStyle(
                                color = StudioDesignTokens.InkPrimary,
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        BasicText(
                            text = "Synced with Settings → Swipe Indicator Style",
                            style = TextStyle(
                                color = StudioDesignTokens.InkMuted,
                                fontSize = 11.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(StudioDesignTokens.Surface3)
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText("✕", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                    }
                }

                // Container Mode (Default | Studio Pill | Frameless)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BasicText(
                        "CONTAINER STYLE",
                        style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        containerOptions.forEach { (modeId, label, _) ->
                            val isSelected = currentContainerMode == modeId
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.16f) else StudioDesignTokens.Surface2)
                                    .border(
                                        1.dp,
                                        if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        onSelectContainerMode(modeId)
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(
                                    label,
                                    style = TextStyle(
                                        color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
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

                // Indicator Style List
                BasicText(
                    "INDICATOR STYLE",
                    style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    styleOptions.forEach { (id, title, desc) ->
                        val isSelected = currentStyle == id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.14f) else StudioDesignTokens.Surface2)
                                .border(
                                    1.dp,
                                    if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    onSelectStyle(id)
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f, fill = false).padding(end = 10.dp)) {
                                BasicText(
                                    text = title,
                                    style = TextStyle(
                                        color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                BasicText(
                                    text = desc,
                                    style = TextStyle(
                                        color = StudioDesignTokens.InkMuted,
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isSelected) {
                                BasicText(
                                    "✓",
                                    style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
