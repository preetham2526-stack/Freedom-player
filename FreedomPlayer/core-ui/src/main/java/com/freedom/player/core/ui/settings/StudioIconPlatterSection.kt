package com.freedom.player.core.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.data.StudioIconSet
import com.freedom.player.core.data.StudioToken
import com.freedom.player.core.ui.R

/**
 * Universal Icon Platter Section for StudioActionTokenBottomSheet.
 * Features:
 * - Top Shelf: Contextual recommendations for the active action token.
 * - Auto-Normalize Icon Size gauge with manual scale override stepper.
 * - Expandable Complete Icon Library browser.
 * - Package Switcher Tabs (Phosphor, Material 3, YouTube Cinema).
 * - Phosphor 5-stage Stroke Weight Switcher (Thin, Light, Regular, Bold, Fill).
 * - Category Filter Chips & Real-time Text Search.
 * - Responsive Multi-Column Tile Grid with Optical Mass Normalization.
 */
@Composable
fun StudioIconPlatterSection(
    currentToken: StudioToken,
    iconSet: String = StudioIconSet.FREEDOM,
    onTokenChange: (StudioToken) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current

    var isExpanded by remember { mutableStateOf(false) }
    var selectedPack by remember { mutableStateOf(StudioIconRegistry.PACK_ALL) }
    var selectedCategory by remember { mutableStateOf(StudioIconRegistry.CAT_ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var phosphorWeight by remember(currentToken.iconWeight) {
        mutableStateOf(currentToken.iconWeight ?: "regular")
    }

    val contextualOptions = remember(currentToken.canonicalId, iconSet) {
        StudioIconRegistry.getContextualRecommendations(currentToken.canonicalId, iconSet)
    }

    val filteredIcons = remember(selectedPack, selectedCategory, searchQuery, phosphorWeight) {
        StudioIconRegistry.filterIcons(
            packFilter = selectedPack,
            categoryFilter = selectedCategory,
            query = searchQuery,
            weight = phosphorWeight
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(StudioDesignTokens.Surface2)
            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(10.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // =====================================================================
        // 1. AUTO-NORMALIZE ICON SIZE & KEYLINE AREA GAUGE
        // =====================================================================
        val autoScaleFactor = remember(currentToken.iconVariant, currentToken.canonicalId) {
            StudioIconRegistry.getNormalizedScale(currentToken.iconVariant ?: currentToken.canonicalId)
        }
        val isManualOverride = currentToken.iconScalePercent != null
        val currentScalePct = (currentToken.iconScalePercent ?: 100f).toInt()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(StudioDesignTokens.Surface3)
                .border(0.75.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BasicText(
                        "Auto-Normalize Icon Size",
                        style = TextStyle(
                            color = StudioDesignTokens.InkPrimary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                if (isManualOverride) StudioDesignTokens.AccentAmber.copy(alpha = 0.20f)
                                else StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f)
                            )
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        BasicText(
                            if (isManualOverride) "Manual" else "Auto Active",
                            style = TextStyle(
                                color = if (isManualOverride) StudioDesignTokens.AccentAmber else StudioDesignTokens.AccentPrimary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
                BasicText(
                    if (isManualOverride) "Custom scale: $currentScalePct% (${(autoScaleFactor * currentScalePct).toInt()}% keyline)"
                    else "Optical area calibrated to ${(autoScaleFactor * 100).toInt()}% keyline",
                    style = TextStyle(
                        color = StudioDesignTokens.InkMuted,
                        fontSize = 10.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (isManualOverride) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(StudioDesignTokens.Surface4)
                            .border(0.75.dp, StudioDesignTokens.Hairline, RoundedCornerShape(4.dp))
                            .clickable {
                                onTokenChange(currentToken.copy(iconScalePercent = null))
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            "Auto",
                            style = TextStyle(
                                color = StudioDesignTokens.AccentPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }

                // Micro Stepper [-5%]
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(StudioDesignTokens.Surface4)
                        .border(0.75.dp, StudioDesignTokens.Hairline, RoundedCornerShape(4.dp))
                        .clickable {
                            val cur = currentToken.iconScalePercent ?: 100f
                            val next = (cur - 5f).coerceIn(60f, 150f)
                            onTokenChange(currentToken.copy(iconScalePercent = next))
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        "-",
                        style = TextStyle(
                            color = StudioDesignTokens.InkPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                BasicText(
                    "$currentScalePct%",
                    style = TextStyle(
                        color = StudioDesignTokens.InkPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    ),
                    modifier = Modifier.widthIn(min = 34.dp)
                )

                // Micro Stepper [+5%]
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(StudioDesignTokens.Surface4)
                        .border(0.75.dp, StudioDesignTokens.Hairline, RoundedCornerShape(4.dp))
                        .clickable {
                            val cur = currentToken.iconScalePercent ?: 100f
                            val next = (cur + 5f).coerceIn(60f, 150f)
                            onTokenChange(currentToken.copy(iconScalePercent = next))
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        "+",
                        style = TextStyle(
                            color = StudioDesignTokens.InkPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }

        // =====================================================================
        // 2. TOP SHELF: CONTEXTUAL RECOMMENDATIONS
        // =====================================================================
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                "RECOMMENDED FOR THIS ACTION",
                style = TextStyle(
                    color = StudioDesignTokens.InkSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            BasicText(
                "${contextualOptions.size} curated",
                style = TextStyle(
                    color = StudioDesignTokens.InkMuted,
                    fontSize = 10.sp
                )
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            contextualOptions.forEach { opt ->
                val isSelected = if (opt.id == "default") {
                    currentToken.iconVariant.isNullOrBlank() || currentToken.iconVariant == "default"
                } else {
                    currentToken.iconVariant == opt.id
                }

                Box(
                    modifier = Modifier
                        .widthIn(min = 72.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.16f)
                            else StudioDesignTokens.Surface3
                        )
                        .border(
                            if (isSelected) 1.5.dp else 0.75.dp,
                            if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable {
                            val newVariant = if (opt.id == "default") null else opt.id
                            onTokenChange(currentToken.copy(iconVariant = newVariant))
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        .padding(vertical = 8.dp, horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Image(
                            painter = painterResource(opt.drawableRes),
                            contentDescription = opt.label,
                            colorFilter = ColorFilter.tint(
                                if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkPrimary
                            ),
                            modifier = Modifier.size(22.dp)
                        )
                        BasicText(
                            opt.label,
                            style = TextStyle(
                                color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // =====================================================================
        // 3. EXPANDABLE COMPLETE ICON LIBRARY TRIGGER BUTTON
        // =====================================================================
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(
                    if (isExpanded) StudioDesignTokens.AccentPrimary.copy(alpha = 0.12f)
                    else StudioDesignTokens.Surface3
                )
                .border(
                    1.dp,
                    if (isExpanded) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline,
                    RoundedCornerShape(8.dp)
                )
                .clickable {
                    isExpanded = !isExpanded
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                .padding(vertical = 10.dp, horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BasicText(
                        "🎨",
                        style = TextStyle(fontSize = 13.sp)
                    )
                    BasicText(
                        "Browse Complete Icon Library",
                        style = TextStyle(
                            color = if (isExpanded) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(StudioDesignTokens.Surface4)
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        BasicText(
                            "${StudioIconRegistry.allIcons.size}+ icons",
                            style = TextStyle(
                                color = StudioDesignTokens.InkMuted,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                }

                BasicText(
                    if (isExpanded) "▲" else "▼",
                    style = TextStyle(
                        color = if (isExpanded) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }

        // =====================================================================
        // 4. EXPANDED ICON PLATTER BODY
        // =====================================================================
        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 4A. Search Input Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(StudioDesignTokens.Surface3)
                        .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BasicText("🔍", style = TextStyle(fontSize = 12.sp))

                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                BasicText(
                                    "Search by name, action, or keyword...",
                                    style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp)
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = StudioDesignTokens.InkPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                cursorBrush = SolidColor(StudioDesignTokens.AccentPrimary),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (searchQuery.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(StudioDesignTokens.Surface4)
                                    .clickable { searchQuery = "" },
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText("✕", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }

                // 4B. Package Filter Pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StudioIconRegistry.packs.forEach { (packKey, packTitle) ->
                        val isSelected = selectedPack == packKey
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f)
                                    else StudioDesignTokens.Surface3
                                )
                                .border(
                                    0.75.dp,
                                    if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline,
                                    RoundedCornerShape(6.dp)
                                )
                                .clickable {
                                    selectedPack = packKey
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                packTitle,
                                style = TextStyle(
                                    color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            )
                        }
                    }
                }

                // 4C. Phosphor Stroke Weight Selector (Visible when Phosphor or All is chosen)
                if (selectedPack in setOf(StudioIconRegistry.PACK_ALL, StudioIconRegistry.PACK_PHOSPHOR)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(StudioDesignTokens.Surface3)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("thin" to "Thin", "light" to "Light", "regular" to "Regular", "bold" to "Bold", "fill" to "Fill").forEach { (wKey, wLabel) ->
                            val isSelected = phosphorWeight.lowercase() == wKey
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSelected) StudioDesignTokens.AccentPrimary else Color.Transparent)
                                    .clickable {
                                        phosphorWeight = wKey
                                        val entry = StudioIconRegistry.findEntry(currentToken.iconVariant ?: "")
                                        if (entry?.phosphorName != null) {
                                            onTokenChange(currentToken.copy(iconWeight = wKey))
                                        }
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    .padding(vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(
                                    wLabel,
                                    style = TextStyle(
                                        color = if (isSelected) Color.Black else StudioDesignTokens.InkSecondary,
                                        fontSize = 10.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                )
                            }
                        }
                    }
                }

                // 4D. Category Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StudioIconRegistry.categories.forEach { (catKey, catTitle) ->
                        val isSelected = selectedCategory == catKey
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f)
                                    else StudioDesignTokens.Surface3
                                )
                                .border(
                                    0.75.dp,
                                    if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline,
                                    RoundedCornerShape(6.dp)
                                )
                                .clickable {
                                    selectedCategory = catKey
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                catTitle,
                                style = TextStyle(
                                    color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            )
                        }
                    }
                }

                // 4E. Results Counter
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicText(
                        "Showing ${filteredIcons.size} icons",
                        style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.sp)
                    )
                    if (currentToken.iconVariant != null && currentToken.iconVariant != "default") {
                        BasicText(
                            "Selected: ${currentToken.iconVariant}",
                            style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // 4F. Responsive Icon Tile Grid (Chunks of 4 items per row)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(StudioDesignTokens.Surface1)
                        .border(0.75.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                        .padding(8.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (filteredIcons.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                "No matching icons found",
                                style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp)
                            )
                        }
                    } else {
                        filteredIcons.chunked(4).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowItems.forEach { (entry, res) ->
                                    val isSelected = currentToken.iconVariant == entry.id
                                    val opticalScale = entry.opticalMass

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f)
                                                else StudioDesignTokens.Surface3
                                            )
                                            .border(
                                                if (isSelected) 1.5.dp else 0.75.dp,
                                                if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline,
                                                RoundedCornerShape(8.dp)
                                            )
                                            .clickable {
                                                onTokenChange(
                                                    currentToken.copy(
                                                        iconVariant = entry.id,
                                                        iconWeight = if (entry.phosphorName != null) phosphorWeight else currentToken.iconWeight
                                                    )
                                                )
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            .padding(vertical = 8.dp, horizontal = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Image(
                                                painter = painterResource(res),
                                                contentDescription = entry.label,
                                                colorFilter = ColorFilter.tint(
                                                    if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkPrimary
                                                ),
                                                modifier = Modifier.size((22f * opticalScale).dp)
                                            )
                                            BasicText(
                                                entry.label,
                                                style = TextStyle(
                                                    color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                                                    fontSize = 9.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                // Empty spacer placeholders to keep last row aligned to 4 columns
                                repeat(4 - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
