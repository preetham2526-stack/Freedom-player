package com.freedom.player.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.freedom.player.core.data.StudioIconSet
import com.freedom.player.core.data.StudioToken
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.R
import com.freedom.player.core.ui.settings.StudioDesignTokens
import com.freedom.player.core.ui.settings.StudioIconRegistry
import com.freedom.player.core.ui.settings.StudioIconVariants

/**
 * Solid Edge-to-Edge Bottom Sheet for Custom Icon Styling (Nova Launcher Architectural Model).
 *
 * Design Invariants:
 * 1. Flush Edge-to-Edge Docking: Docks flush to bottom with 0dp side margins, reclaiming ~96dp of horizontal width.
 * 2. Solid Nova Canvas: Single flat dark background (#14171A) eliminating nested card-in-card glossy shelves.
 * 3. Icon Suite Mode Selector: [ Follow Master Suite ] vs [ Custom Override ] for clean architectural symmetry with pills.
 * 4. 1:1 Live Preview: Direct on-canvas stage with split lighting and [ Idle ] vs [ Active ] interactive state tester.
 * 5. Full-Width Grid: Spacious 4-column responsive icon library with zero nested padding squeeze.
 * 6. Sticky Footer: [ Cancel ] (ghost) + [ Apply Changes ] (solid pill).
 */
@Composable
fun CustomIconDesignerDialog(
    initialToken: StudioToken,
    iconSet: String = StudioIconSet.MATERIAL_3,
    targetTokenLabel: String = "Action Button",
    isMasterDesigner: Boolean = false,
    onApply: (StudioToken) -> Unit,
    onResetToMaster: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val colors = LocalFreedomColors.current
    val configuration = LocalConfiguration.current
    val maxSheetHeight = (configuration.screenHeightDp.dp * 0.90f)

    // Local draft state for interactive preview & editing
    var currentToken by remember(initialToken) {
        mutableStateOf(initialToken)
    }

    // Mode Selector: Follow Master vs Custom Override
    var isCustomOverride by remember(initialToken.iconVariant, initialToken.iconScalePercent, initialToken.iconWeight) {
        mutableStateOf(
            (!initialToken.iconVariant.isNullOrBlank() && initialToken.iconVariant != "default") ||
            initialToken.iconScalePercent != null ||
            (initialToken.iconWeight != null && initialToken.iconWeight != "regular")
        )
    }

    var testActiveState by remember { mutableStateOf(false) }

    // Icon library filtering state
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

    // Auto-normalize optical calculation
    val autoScaleFactor = remember(currentToken.iconVariant, currentToken.canonicalId) {
        StudioIconRegistry.getNormalizedScale(currentToken.iconVariant ?: currentToken.canonicalId)
    }
    val isManualOverride = currentToken.iconScalePercent != null
    val currentScalePct = (currentToken.iconScalePercent ?: 100f).toInt()

    val solidBg = StudioDesignTokens.Surface2
    val solidSurface = StudioDesignTokens.Surface1
    val solidSurfaceSubtle = StudioDesignTokens.Surface3

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(StudioDesignTokens.ScrimModalDim)
                .clickable { onDismiss() },
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxSheetHeight)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(solidBg)
                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .clickable(enabled = false) {}
                    .padding(horizontal = 18.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // =====================================================================
                // 1. DRAG HANDLE
                // =====================================================================
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(36.dp)
                        .height(4.dp)
                        .background(StudioDesignTokens.HairlineStrong, CircleShape)
                )

                // =====================================================================
                // 2. HEADER BAR
                // =====================================================================
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        BasicText(
                            text = if (isMasterDesigner) "Master Icon Suite" else "Icon Style & Family",
                            style = TextStyle(
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        BasicText(
                            text = targetTokenLabel,
                            style = TextStyle(
                                color = colors.playerAccent,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Reset to Master Button [↺]
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .clickable {
                                    TactileHaptics.tick(view, context)
                                    isCustomOverride = false
                                    currentToken = currentToken.copy(iconVariant = null, iconWeight = null, iconScalePercent = null)
                                    onResetToMaster()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                text = "↺",
                                style = TextStyle(
                                    color = Color(0xFFCBD5E1),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }

                        // Close [✕] Button
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .clickable {
                                    TactileHaptics.tick(view, context)
                                    onDismiss()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                text = "✕",
                                style = TextStyle(
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }

                // =====================================================================
                // 3. ICON SUITE MODE SELECTOR (FOLLOW MASTER vs CUSTOM OVERRIDE)
                // =====================================================================
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(solidSurface)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Follow Master Suite
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (!isCustomOverride) Color(0xFF3584E4) else Color.Transparent)
                            .clickable {
                                TactileHaptics.tick(view, context)
                                isCustomOverride = false
                                currentToken = currentToken.copy(
                                    iconVariant = null,
                                    iconWeight = null,
                                    iconScalePercent = null
                                )
                            }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            text = "🌐 Follow Master Suite",
                            style = TextStyle(
                                color = if (!isCustomOverride) Color.White else StudioDesignTokens.InkSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = if (!isCustomOverride) FontWeight.Bold else FontWeight.Medium
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Custom Override
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (isCustomOverride) Color(0xFF3584E4) else Color.Transparent)
                            .clickable {
                                TactileHaptics.tick(view, context)
                                isCustomOverride = true
                            }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            text = "🎨 Custom Override",
                            style = TextStyle(
                                color = if (isCustomOverride) Color.White else StudioDesignTokens.InkSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = if (isCustomOverride) FontWeight.Bold else FontWeight.Medium
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // =====================================================================
                // 4. 1:1 LIVE PREVIEW STAGE (DIRECT ON CANVAS)
                // =====================================================================
                val resolvedDrawable = remember(
                    currentToken.canonicalId,
                    currentToken.iconVariant,
                    currentToken.iconWeight,
                    iconSet,
                    testActiveState
                ) {
                    StudioIconVariants.resolveStateDrawable(
                        token = currentToken,
                        iconSet = iconSet,
                        isActive = testActiveState,
                        isPlaying = testActiveState,
                        isLocked = testActiveState,
                        isMuted = testActiveState,
                        loopState = if (testActiveState) "one" else "off",
                        isCastConnected = testActiveState,
                        isSubtitleActive = testActiveState,
                        isBookmarkSaved = testActiveState
                    )
                }

                val effectiveScale = (autoScaleFactor * (currentToken.iconScalePercent ?: 100f) / 100f)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF0B0D0F))
                        .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = if (testActiveState) 0.16f else 0.08f))
                                    .border(
                                        1.dp,
                                        if (testActiveState) colors.playerAccent.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.15f),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(resolvedDrawable),
                                    contentDescription = "Preview Icon",
                                    colorFilter = ColorFilter.tint(
                                        if (testActiveState) colors.playerAccent else Color.White
                                    ),
                                    modifier = Modifier.size((28f * effectiveScale).dp)
                                )
                            }

                            Column(
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.weight(1f, fill = false)
                            ) {
                                val variantTag = when {
                                    !isCustomOverride || currentToken.iconVariant.isNullOrBlank() || currentToken.iconVariant == "default" ->
                                        "Master (${StudioIconSet.displayName(iconSet)})"
                                    currentToken.iconVariant?.startsWith("ph_") == true || currentToken.iconVariant == "phosphor" ->
                                        "Phosphor (${currentToken.iconWeight ?: "regular"})"
                                    else -> StudioIconRegistry.resolveEntryLabel(currentToken.iconVariant)
                                        ?: when {
                                            currentToken.iconVariant?.startsWith("sharp_") == true || currentToken.iconVariant == "sharp" || currentToken.iconVariant == "youtube" ->
                                                "YouTube Cinema"
                                            currentToken.iconVariant?.startsWith("yt_") == true || currentToken.iconVariant?.startsWith("morphe_") == true || currentToken.iconVariant == "morphe_yt" ->
                                                "Morphe / YT"
                                            currentToken.iconVariant?.startsWith("classic_") == true || currentToken.iconVariant == "classic" ->
                                                "Classic / MX"
                                            currentToken.iconVariant?.startsWith("ms_") == true ->
                                                "Material Symbols"
                                            currentToken.iconVariant?.startsWith("freedom_") == true || currentToken.iconVariant == "freedom_canvas" ->
                                                "Freedom Canvas"
                                            currentToken.iconVariant?.startsWith("m3_") == true || currentToken.iconVariant == "m3" || currentToken.iconVariant == "rounded" ->
                                                "Material 3"
                                            else -> currentToken.iconVariant ?: "Custom"
                                        }
                                }

                                BasicText(
                                    text = variantTag,
                                    style = TextStyle(
                                        color = Color.White,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                BasicText(
                                    text = if (!isCustomOverride) "Inherited from Global Suite · ${(effectiveScale * 100).toInt()}% keyline"
                                           else "Custom Override · ${(effectiveScale * 100).toInt()}% keyline",
                                    style = TextStyle(
                                        color = StudioDesignTokens.InkMuted,
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Interactive Idle / Active Toggle
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(0.75.dp, Color.White.copy(alpha = 0.15f), CircleShape)
                                .clickable {
                                    TactileHaptics.tick(view, context)
                                    testActiveState = !testActiveState
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (testActiveState) colors.playerAccent else Color(0xFF64748B))
                                )
                                BasicText(
                                    text = if (testActiveState) "● Active" else "◯ Idle",
                                    style = TextStyle(
                                        color = if (testActiveState) colors.playerAccent else Color(0xFFCBD5E1),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }

                // =====================================================================
                // 5. SCROLLABLE BODY CONTENT (NATURAL FULL-WIDTH SCROLLING)
                // =====================================================================
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (!isCustomOverride) {
                        // Inheriting from Master Mode: Clean compact single-line capsule
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(solidSurface)
                                .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(10.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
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
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF3584E4))
                                    )
                                    BasicText(
                                        text = "Active Suite: ${StudioIconSet.displayName(iconSet)}",
                                        style = TextStyle(
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.White.copy(alpha = 0.08f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    BasicText(
                                        text = "Master Synced",
                                        style = TextStyle(
                                            color = StudioDesignTokens.InkMuted,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    } else {
                        // Custom Override Mode: Curated shelf, scale stepper & full icon catalog

                        // 5A. Optical Scale Adjustment Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(solidSurface)
                                .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                BasicText(
                                    "Optical Scale Adjustment",
                                    style = TextStyle(
                                        color = Color.White,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                BasicText(
                                    if (isManualOverride) "Manual: $currentScalePct% (${(effectiveScale * 100).toInt()}% keyline)"
                                    else "Auto calibrated: ${(autoScaleFactor * 100).toInt()}% keyline",
                                    style = TextStyle(
                                        color = StudioDesignTokens.InkMuted,
                                        fontSize = 10.5.sp
                                    )
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isManualOverride) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(solidSurfaceSubtle)
                                            .clickable {
                                                TactileHaptics.tick(view, context)
                                                currentToken = currentToken.copy(iconScalePercent = null)
                                            }
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        BasicText("Auto", style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold))
                                    }
                                }

                                // Stepper [-5%]
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(solidSurfaceSubtle)
                                        .clickable {
                                            TactileHaptics.tick(view, context)
                                            val cur = currentToken.iconScalePercent ?: 100f
                                            val next = (cur - 5f).coerceIn(60f, 150f)
                                            currentToken = currentToken.copy(iconScalePercent = next)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText("-", style = TextStyle(color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold))
                                }

                                BasicText(
                                    "$currentScalePct%",
                                    style = TextStyle(color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                                    modifier = Modifier.widthIn(min = 36.dp)
                                )

                                // Stepper [+5%]
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(solidSurfaceSubtle)
                                        .clickable {
                                            TactileHaptics.tick(view, context)
                                            val cur = currentToken.iconScalePercent ?: 100f
                                            val next = (cur + 5f).coerceIn(60f, 150f)
                                            currentToken = currentToken.copy(iconScalePercent = next)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText("+", style = TextStyle(color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold))
                                }
                            }
                        }

                        // 5B. Curated Recommended Shelf
                        if (contextualOptions.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                        "${contextualOptions.size} styles",
                                        style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.sp)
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
                                                .widthIn(min = 78.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (isSelected) Color(0xFF3584E4).copy(alpha = 0.20f) else solidSurface)
                                                .border(
                                                    if (isSelected) 1.5.dp else 0.75.dp,
                                                    if (isSelected) Color(0xFF3584E4) else StudioDesignTokens.Hairline,
                                                    RoundedCornerShape(12.dp)
                                                )
                                                .clickable {
                                                    TactileHaptics.tick(view, context)
                                                    val newVariant = if (opt.id == "default") null else opt.id
                                                    currentToken = currentToken.copy(iconVariant = newVariant)
                                                }
                                                .padding(vertical = 10.dp, horizontal = 12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Image(
                                                    painter = painterResource(opt.drawableRes),
                                                    contentDescription = opt.label,
                                                    colorFilter = ColorFilter.tint(
                                                        if (isSelected) Color(0xFF3584E4) else Color.White
                                                    ),
                                                    modifier = Modifier.size(24.dp)
                                                )
                                                BasicText(
                                                    opt.label,
                                                    style = TextStyle(
                                                        color = if (isSelected) Color(0xFF3584E4) else StudioDesignTokens.InkSecondary,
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
                            }
                        }

                        // 5C. Full Icon Library Browser
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            BasicText(
                                "ALL ICONS CATALOG",
                                style = TextStyle(
                                    color = StudioDesignTokens.InkSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )

                            // Search Bar
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(solidSurface)
                                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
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
                                                "Search icons by name, action, or tag...",
                                                style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.5.sp)
                                            )
                                        }
                                        BasicTextField(
                                            value = searchQuery,
                                            onValueChange = { searchQuery = it },
                                            singleLine = true,
                                            textStyle = TextStyle(
                                                color = Color.White,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Medium
                                            ),
                                            cursorBrush = SolidColor(Color(0xFF3584E4)),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }

                                    if (searchQuery.isNotEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(solidSurfaceSubtle)
                                                .clickable { searchQuery = "" },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            BasicText("✕", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold))
                                        }
                                    }
                                }
                            }

                            // Pack Filters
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
                                            .clip(CircleShape)
                                            .background(if (isSelected) Color(0xFF3584E4) else solidSurface)
                                            .border(0.75.dp, if (isSelected) Color(0xFF3584E4) else StudioDesignTokens.Hairline, CircleShape)
                                            .clickable {
                                                TactileHaptics.tick(view, context)
                                                selectedPack = packKey
                                            }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        BasicText(
                                            packTitle,
                                            style = TextStyle(
                                                color = if (isSelected) Color.White else StudioDesignTokens.InkSecondary,
                                                fontSize = 10.5.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        )
                                    }
                                }
                            }

                            // Phosphor Stroke Weight Selector (Visible when Phosphor or All is chosen)
                            if (selectedPack in setOf(StudioIconRegistry.PACK_ALL, StudioIconRegistry.PACK_PHOSPHOR)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(solidSurface)
                                        .padding(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf("thin" to "Thin", "light" to "Light", "regular" to "Regular", "bold" to "Bold", "fill" to "Fill").forEach { (wKey, wLabel) ->
                                        val isSelected = phosphorWeight.lowercase() == wKey
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (isSelected) Color(0xFF3584E4) else Color.Transparent)
                                                .clickable {
                                                    TactileHaptics.tick(view, context)
                                                    phosphorWeight = wKey
                                                    val entry = StudioIconRegistry.findEntry(currentToken.iconVariant ?: "")
                                                    if (entry?.phosphorName != null) {
                                                        currentToken = currentToken.copy(iconWeight = wKey)
                                                    }
                                                }
                                                .padding(vertical = 5.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            BasicText(
                                                wLabel,
                                                style = TextStyle(
                                                    color = if (isSelected) Color.White else StudioDesignTokens.InkSecondary,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                )
                                            )
                                        }
                                    }
                                }
                            }

                            // Category Filter Chips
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
                                            .clip(CircleShape)
                                            .background(if (isSelected) Color(0xFF3584E4).copy(alpha = 0.20f) else solidSurface)
                                            .border(0.75.dp, if (isSelected) Color(0xFF3584E4) else StudioDesignTokens.Hairline, CircleShape)
                                            .clickable {
                                                TactileHaptics.tick(view, context)
                                                selectedCategory = catKey
                                            }
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        BasicText(
                                            catTitle,
                                            style = TextStyle(
                                                color = if (isSelected) Color(0xFF3584E4) else StudioDesignTokens.InkSecondary,
                                                fontSize = 10.5.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        )
                                    }
                                }
                            }

                            // Results Counter
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BasicText("Showing ${filteredIcons.size} icons", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.sp))
                                if (currentToken.iconVariant != null && currentToken.iconVariant != "default") {
                                    BasicText(
                                        "Selected: ${currentToken.iconVariant}",
                                        style = TextStyle(color = Color(0xFF3584E4), fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Full-Width 4-Column Grid (No nested shelf padding)
                            if (filteredIcons.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText("No matching icons found", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.5.sp))
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(if (isSelected) Color(0xFF3584E4).copy(alpha = 0.20f) else solidSurface)
                                                        .border(
                                                            if (isSelected) 1.5.dp else 0.75.dp,
                                                            if (isSelected) Color(0xFF3584E4) else StudioDesignTokens.Hairline,
                                                            RoundedCornerShape(12.dp)
                                                        )
                                                        .clickable {
                                                            TactileHaptics.tick(view, context)
                                                            currentToken = currentToken.copy(
                                                                iconVariant = entry.id,
                                                                iconWeight = if (entry.phosphorName != null) phosphorWeight else currentToken.iconWeight
                                                            )
                                                        }
                                                        .padding(vertical = 10.dp, horizontal = 4.dp),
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
                                                                if (isSelected) Color(0xFF3584E4) else Color.White
                                                            ),
                                                            modifier = Modifier.size((22f * opticalScale).dp)
                                                        )
                                                        BasicText(
                                                            entry.label,
                                                            style = TextStyle(
                                                                color = if (isSelected) Color(0xFF3584E4) else StudioDesignTokens.InkSecondary,
                                                                fontSize = 9.sp,
                                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                            ),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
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

                // =====================================================================
                // 6. STICKY FOOTER ACTION BUTTONS
                // =====================================================================
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                TactileHaptics.tick(view, context)
                                onDismiss()
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        BasicText(
                            text = "Cancel",
                            style = TextStyle(
                                color = Color(0xFF94A3B8),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }

                    Box(
                        modifier = Modifier
                            .height(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF3584E4))
                            .clickable {
                                TactileHaptics.click(view, context)
                                onApply(currentToken)
                                onDismiss()
                            }
                            .padding(horizontal = 22.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            text = if (isMasterDesigner) "Apply Suite" else "Apply Changes",
                            style = TextStyle(
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }
    }
}
