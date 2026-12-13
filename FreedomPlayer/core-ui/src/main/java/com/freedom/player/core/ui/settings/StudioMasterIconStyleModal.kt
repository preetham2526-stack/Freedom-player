package com.freedom.player.core.ui.settings

import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.freedom.player.core.data.StudioIconSet
import com.freedom.player.core.ui.R
import com.freedom.player.core.ui.components.touchTarget

private data class MasterIconSuiteCard(
    val suiteId: String,
    val title: String,
    val description: String,
    val primaryPreviewRes: Int,
    val secondaryPreviewRes: Int
)

/**
 * Dedicated visual selector modal for switching between all 6 Master Icon Suites:
 * Material 3, Phosphor, YouTube Cinema, Morphe / Original YT, Classic / MX, and Freedom Canvas & Symbols.
 */
@Composable
internal fun StudioMasterIconStyleModal(
    currentIconSet: String,
    hasCustomOverrides: Boolean = false,
    onSelectStyle: (String) -> Unit,
    onResetCustomOverrides: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val configuration = LocalConfiguration.current
    val maxSheetHeight = (configuration.screenHeightDp.dp * 0.88f)
    val normalizedCurrent = StudioIconSet.normalize(currentIconSet)

    val options = listOf(
        MasterIconSuiteCard(
            suiteId = StudioIconSet.MATERIAL_3,
            title = "Material 3 (Rounded)",
            description = "Soft organic curves and filleted corners. Standard Android Material You aesthetic.",
            primaryPreviewRes = R.drawable.ic_m3_play,
            secondaryPreviewRes = R.drawable.ic_m3_subtitles_outline
        ),
        MasterIconSuiteCard(
            suiteId = StudioIconSet.PHOSPHOR,
            title = "Phosphor Precision (Multi-Weight)",
            description = "Technical icon suite with 5 unified stroke weights (Thin to Fill) and calibrated optics.",
            primaryPreviewRes = R.drawable.ic_phosphor_play_regular,
            secondaryPreviewRes = R.drawable.ic_phosphor_closed_captioning_regular
        ),
        MasterIconSuiteCard(
            suiteId = StudioIconSet.YOUTUBE_CINEMA,
            title = "YouTube Cinema (Sharp)",
            description = "Razor-sharp geometric vectors, Euclidean triangles, and crisp rectangular slabs.",
            primaryPreviewRes = R.drawable.ic_sharp_play,
            secondaryPreviewRes = R.drawable.ic_sharp_subtitles_outline
        ),
        MasterIconSuiteCard(
            suiteId = StudioIconSet.MORPHE_YT,
            title = "Morphe / Original YouTube",
            description = "Authentic Morphe & original YouTube player vectors with Cinema Sharp fallback.",
            primaryPreviewRes = R.drawable.yt_ic_play,
            secondaryPreviewRes = R.drawable.yt_ic_closed_caption
        ),
        MasterIconSuiteCard(
            suiteId = StudioIconSet.CLASSIC_MX,
            title = "Classic / MX Style",
            description = "Classic media player transport & MX-inspired vectors with Material 3 fallback.",
            primaryPreviewRes = R.drawable.ic_play,
            secondaryPreviewRes = R.drawable.ic_subtitle_track
        ),
        MasterIconSuiteCard(
            suiteId = StudioIconSet.FREEDOM_CANVAS,
            title = "Freedom Canvas & Symbols",
            description = "Freedom's bespoke wireframe silhouettes paired with Material Symbols outlines.",
            primaryPreviewRes = R.drawable.ic_freedom_super_reticle,
            secondaryPreviewRes = R.drawable.ic_freedom_audio_wave
        )
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxSheetHeight)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(StudioDesignTokens.Surface2)
                    .border(
                        StudioDesignTokens.HairlineStroke,
                        StudioDesignTokens.BorderHairline,
                        RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                    )
                    .clickable(enabled = false) {}
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Drag Handle
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 2.dp, bottom = 2.dp)
                        .size(width = 36.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(StudioDesignTokens.InkSubtle)
                )

                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        BasicText(
                            "Master Icon Style",
                            style = TextStyle(
                                color = StudioDesignTokens.InkPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        BasicText(
                            "Select global geometric personality (6 suites)",
                            style = TextStyle(
                                color = StudioDesignTokens.InkMuted,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .touchTarget()
                            .clip(CircleShape)
                            .background(StudioDesignTokens.Surface3)
                            .border(1.dp, StudioDesignTokens.Hairline, CircleShape)
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            "✕",
                            style = TextStyle(
                                color = StudioDesignTokens.InkMuted,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }

                // Scrollable 6 Visual Personality Cards
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    options.forEach { card ->
                        val isSelected = normalizedCurrent == card.suiteId
                        val borderColor = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline
                        val cardBg = if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.12f) else StudioDesignTokens.Surface2

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(cardBg)
                                .border(if (isSelected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(16.dp))
                                .clickable {
                                    onSelectStyle(card.suiteId)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Glyphs Preview Badge
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                                        .border(
                                            1.dp,
                                            if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline,
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Image(
                                            painter = painterResource(card.primaryPreviewRes),
                                            contentDescription = null,
                                            colorFilter = ColorFilter.tint(
                                                if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkPrimary
                                            ),
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Image(
                                            painter = painterResource(card.secondaryPreviewRes),
                                            contentDescription = null,
                                            colorFilter = ColorFilter.tint(
                                                if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkPrimary
                                            ),
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }

                                // Text block
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        BasicText(
                                            card.title,
                                            style = TextStyle(
                                                color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )

                                        if (isSelected) {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(StudioDesignTokens.AccentPrimary),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                BasicText(
                                                    "✓",
                                                    style = TextStyle(
                                                        color = StudioDesignTokens.OnAccentPrimary,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                )
                                            }
                                        }
                                    }

                                    BasicText(
                                        card.description,
                                        style = TextStyle(
                                            color = StudioDesignTokens.InkMuted,
                                            fontSize = 11.sp,
                                            lineHeight = 15.sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Optional Reset All Custom Overrides button (preserves custom overrides by default)
                if (hasCustomOverrides && onResetCustomOverrides != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.AccentAmber.copy(alpha = 0.45f), CircleShape)
                            .clickable {
                                onResetCustomOverrides()
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            "↺ Reset All Custom Token Icons to Master",
                            style = TextStyle(
                                color = StudioDesignTokens.AccentAmber,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Sticky Done Button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(CircleShape)
                        .background(StudioDesignTokens.AccentPrimary)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        "Done",
                        style = TextStyle(color = StudioDesignTokens.OnAccentPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}
