package com.freedom.player.core.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.freedom.player.core.data.StudioActiveColorMode
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.settings.StudioDesignTokens
import kotlin.math.roundToInt

/**
 * Material 3 Expressive Dedicated Window for Custom Pill Styling.
 *
 * Design Invariants:
 * 1. Independent Window: Never nested inside a bottom sheet, completely avoiding gesture collisions
 *    and multi-scrim darkening traps.
 * 2. Live Split-Scene Stage: Floats the live target pill across a split night/daylight background
 *    so the user immediately sees both dark-scene rim visibility and high-key glare contrast.
 * 3. Categorized M3 Expressive Tabs: Organizes complex optical knobs into 4 clean pill tabs
 *    (Presets, Color & Optics, Depth & Shadow, Geometry & Shape) with zero scroll fatigue.
 * 4. Zero Trap Rule: Includes a dedicated [ Reset to Master ] action so users can experiment freely
 *    and return to the global layout master style with a single tap.
 */
@Composable
fun CustomPillDesignerDialog(
    initialSpec: PillSpec?,
    targetTokenLabel: String = "Action Button",
    targetTokenIcon: @Composable () -> Unit = {
        BasicText(
            text = "★",
            style = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        )
    },
    isMasterDesigner: Boolean = false,
    masterPillsEnabled: Boolean = true,
    onApplyMaster: ((PillSpec, Boolean) -> Unit)? = null,
    onApply: (PillSpec) -> Unit,
    onResetToMaster: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val colors = LocalFreedomColors.current
    val isCompactHeight = LocalConfiguration.current.screenHeightDp < 520

    // Local state for interactive editing
    var currentSpec by remember(initialSpec) {
        mutableStateOf(initialSpec ?: PillRecipe.legitAppleDefault())
    }
    var isMasterPillsOn by remember(masterPillsEnabled) {
        mutableStateOf(masterPillsEnabled)
    }
    var selectedTab by remember { mutableStateOf(0) }
    var testActiveState by remember { mutableStateOf(false) }
    var showFillColorPicker by remember { mutableStateOf(false) }
    var showBorderColorPicker by remember { mutableStateOf(false) }
    var showActiveGlowColorPicker by remember { mutableStateOf(false) }
    val resolvedStageActiveColor = StudioActiveStateResolver.resolvePillActiveColor(
        spec = currentSpec,
        themeAccent = colors.playerAccent
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .clickable(onClick = onDismiss)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(if (isCompactHeight) 0.96f else 0.92f)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(StudioDesignTokens.Surface2)
                    .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.BorderHairline, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent()
                            }
                        }
                    }
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                // Drag Handle
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 2.dp, bottom = 6.dp)
                        .size(width = 36.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.20f))
                )
                // 1. Header Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BasicText(
                                text = if (isMasterDesigner) "Pill Designer" else "Custom Pill",
                                style = TextStyle(
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(colors.playerAccent.copy(alpha = 0.16f))
                                    .border(1.dp, colors.playerAccent.copy(alpha = 0.35f), CircleShape)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                BasicText(
                                    text = targetTokenLabel,
                                    style = TextStyle(
                                        color = colors.playerAccent,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        val selectedRecipeName = PillRecipe.getRecipeDisplayName(currentSpec.recipe)
                        val isDefaultRecipe = currentSpec.recipe == PillRecipe.LEGIT_APPLE_DEFAULT &&
                            !currentSpec.isModifiedFrom(PillRecipe.legitAppleDefault())
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            BasicText(
                                text = "Selected: $selectedRecipeName",
                                style = TextStyle(
                                    color = Color(0xFFCBD5E1),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (isDefaultRecipe) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFF10B981).copy(alpha = 0.22f))
                                        .border(1.dp, Color(0xFF10B981).copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    BasicText(
                                        text = "DEFAULT",
                                        style = TextStyle(color = Color(0xFF6EE7B7), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                            if (currentSpec.isLocked) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFFF59E0B).copy(alpha = 0.20f))
                                        .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    BasicText(
                                        text = "🔒 LOCKED",
                                        style = TextStyle(color = Color(0xFFFDE68A), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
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
                                    onResetToMaster()
                                    onDismiss()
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

                val stageAndTabsContent: @Composable () -> Unit = {
                    if (isMasterDesigner) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (isMasterPillsOn) colors.playerAccent else Color.Transparent)
                                .clickable {
                                    TactileHaptics.tick(view, context)
                                    isMasterPillsOn = true
                                }
                                .padding(vertical = 7.dp, horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                text = "Pills ON (Glass)",
                                style = TextStyle(
                                    color = if (isMasterPillsOn) Color.White else Color(0xFF94A3B8),
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isMasterPillsOn) FontWeight.Bold else FontWeight.Medium
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (!isMasterPillsOn) colors.playerAccent else Color.Transparent)
                                .clickable {
                                    TactileHaptics.tick(view, context)
                                    isMasterPillsOn = false
                                }
                                .padding(vertical = 7.dp, horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                text = "Frameless (No Pills)",
                                style = TextStyle(
                                    color = if (!isMasterPillsOn) Color.White else Color(0xFF94A3B8),
                                    fontSize = 11.5.sp,
                                    fontWeight = if (!isMasterPillsOn) FontWeight.Bold else FontWeight.Medium
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                } else {
                    Spacer(modifier = Modifier.height(14.dp))
                }

                // 2. Live Interactive Split-Canvas Stage (Night vs Daylight Glare)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isCompactHeight) 64.dp else 125.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(18.dp))
                ) {
                    // Split Canvas Background: Left half dark cinema, right half bright glare
                    Row(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF07080D), Color(0xFF131722))
                                    )
                                )
                                .padding(8.dp),
                            contentAlignment = Alignment.TopStart
                        ) {
                            BasicText(
                                text = "NIGHT SCENE",
                                style = TextStyle(
                                    color = Color.White.copy(alpha = 0.40f),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFFE2E8F0), Color(0xFFCBD5E1))
                                    )
                                )
                                .padding(8.dp),
                            contentAlignment = Alignment.TopEnd
                        ) {
                            BasicText(
                                text = "DAYLIGHT GLARE",
                                style = TextStyle(
                                    color = Color.Black.copy(alpha = 0.50f),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }

                    // Live Target Pill floating in the exact center over the split boundary
                    val isTextToken = targetTokenLabel.contains("Title", ignoreCase = true) ||
                        targetTokenLabel.contains("Time", ignoreCase = true) ||
                        targetTokenLabel.contains("Timestamp", ignoreCase = true) ||
                        targetTokenLabel.contains("Chapter", ignoreCase = true)

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isMasterDesigner) {
                            val discMetrics = StudioPillSizing.resolveActionDiscMetrics(
                                token = com.freedom.player.core.data.StudioToken(id = "preview_master_disc"),
                                baseSpec = currentSpec,
                                hasPill = isMasterPillsOn,
                                isHero = false,
                                scaleFactor = 1.0f
                            )
                            val discSpec = currentSpec.copy(
                                heightDp = discMetrics.discDp,
                                widthDp = discMetrics.discDp,
                                paddingHDp = 0f,
                                paddingVDp = 0f,
                                shape = discMetrics.resolvedShape,
                                cornerRadiusDp = discMetrics.resolvedCornerRadiusDp
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                FreedomPill(
                                    spec = discSpec,
                                    hasPill = isMasterPillsOn,
                                    isActive = false,
                                    activeColor = resolvedStageActiveColor,
                                    glowEnabled = currentSpec.activeGlowEnabled,
                                    onClick = { TactileHaptics.tick(view, context) }
                                ) {
                                    val fg = LocalFreedomPillContentColor.current
                                    BasicText(
                                        text = "⏪",
                                        style = TextStyle(color = fg, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    )
                                }
                                FreedomPill(
                                    spec = discSpec,
                                    hasPill = isMasterPillsOn,
                                    isActive = testActiveState,
                                    activeColor = resolvedStageActiveColor,
                                    glowEnabled = currentSpec.activeGlowEnabled,
                                    onClick = { TactileHaptics.tick(view, context) }
                                ) {
                                    val fg = LocalFreedomPillContentColor.current
                                    BasicText(
                                        text = if (testActiveState) "⏸" else "▶",
                                        style = TextStyle(color = fg, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    )
                                }
                                FreedomPill(
                                    spec = currentSpec,
                                    hasPill = isMasterPillsOn,
                                    isActive = testActiveState,
                                    activeColor = resolvedStageActiveColor,
                                    glowEnabled = currentSpec.activeGlowEnabled,
                                    onClick = { TactileHaptics.tick(view, context) }
                                ) {
                                    val fg = LocalFreedomPillContentColor.current
                                    BasicText(
                                        text = "04:12 / 24:00",
                                        style = TextStyle(color = fg, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold),
                                        maxLines = 1
                                    )
                                }
                            }
                        } else if (!isTextToken) {
                            val stageMetrics = StudioPillSizing.resolveActionDiscMetrics(
                                token = com.freedom.player.core.data.StudioToken(id = "preview_action"),
                                baseSpec = currentSpec,
                                hasPill = true,
                                isHero = false,
                                scaleFactor = 1.0f
                            )
                            val stageSpec = currentSpec.copy(
                                heightDp = stageMetrics.discDp,
                                widthDp = stageMetrics.discDp,
                                paddingHDp = 0f,
                                paddingVDp = 0f,
                                shape = stageMetrics.resolvedShape,
                                cornerRadiusDp = stageMetrics.resolvedCornerRadiusDp
                            )
                            FreedomPill(
                                spec = stageSpec,
                                hasPill = true,
                                isActive = testActiveState,
                                activeColor = resolvedStageActiveColor,
                                glowEnabled = currentSpec.activeGlowEnabled,
                                onClick = {
                                    TactileHaptics.tick(view, context)
                                }
                            ) {
                                Box(
                                    modifier = Modifier.size(stageMetrics.iconDp.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    targetTokenIcon()
                                }
                            }
                        } else {
                            FreedomPill(
                                spec = currentSpec,
                                hasPill = true,
                                isActive = testActiveState,
                                activeColor = resolvedStageActiveColor,
                                glowEnabled = currentSpec.activeGlowEnabled,
                                onClick = {
                                    TactileHaptics.tick(view, context)
                                }
                            ) {
                                targetTokenIcon()
                                Spacer(modifier = Modifier.width(4.dp))
                                BasicText(
                                    text = targetTokenLabel,
                                    style = TextStyle(
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }
                    }

                    // Stage Active Toggle Simulator Chip (Bottom Right)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (testActiveState) colors.playerAccent.copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.55f))
                            .clickable {
                                TactileHaptics.tick(view, context)
                                testActiveState = !testActiveState
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        BasicText(
                            text = if (testActiveState) "Simulate Active: ON" else "Simulate Active: OFF",
                            style = TextStyle(
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 3. M3 Expressive Category Tabs
                val tabTitles = listOf("📑 Presets", "🎨 Style", "💧 Blur", "📐 Shape")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    tabTitles.forEachIndexed { index, title ->
                        val isSelected = selectedTab == index
                        val bg by animateColorAsState(
                            targetValue = if (isSelected) colors.playerAccent else Color.Transparent,
                            animationSpec = tween(150),
                            label = "tabBg"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(8.dp))
                                .background(bg)
                                .clickable {
                                    TactileHaptics.tick(view, context)
                                    selectedTab = index
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                text = title,
                                style = TextStyle(
                                    color = if (isSelected) Color.White else Color(0xFF94A3B8),
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                }

                if (!isCompactHeight) {
                    stageAndTabsContent()
                }

                // 4. Tab Content Area (Scrollable Deck)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (isCompactHeight) {
                        stageAndTabsContent()
                    }
                    when (selectedTab) {
                        0 -> PresetsDeck(
                            currentSpec = currentSpec,
                            onSelectRecipe = { recipeId ->
                                TactileHaptics.tick(view, context)
                                currentSpec = PillRecipe.fromId(recipeId).copy(
                                    activeGlowEnabled = currentSpec.activeGlowEnabled,
                                    activeColorMode = currentSpec.activeColorMode,
                                    activeColorHex = currentSpec.activeColorHex
                                )
                            }
                        )
                        1 -> {
                            ActiveGlowSection(
                                spec = currentSpec,
                                colors = colors,
                                isLocked = currentSpec.isLocked,
                                onToggleGlow = { enabled ->
                                    TactileHaptics.tick(view, context)
                                    currentSpec = currentSpec.copy(activeGlowEnabled = enabled)
                                },
                                onSelectColorMode = { mode ->
                                    TactileHaptics.tick(view, context)
                                    currentSpec = currentSpec.copy(activeColorMode = mode)
                                },
                                onRequestCustomColor = {
                                    TactileHaptics.tick(view, context)
                                    showActiveGlowColorPicker = true
                                },
                                onUpdateLockedIntensity = { transform ->
                                    if (!currentSpec.isLocked) currentSpec = transform(currentSpec)
                                }
                            )
                            if (currentSpec.isLocked) {
                                LockedPresetBanner(
                                    recipeName = currentSpec.recipe,
                                    onDuplicateAndCustomize = {
                                        currentSpec = currentSpec.copy(recipe = PillRecipe.CUSTOM)
                                    }
                                )
                            }
                            Box(modifier = if (currentSpec.isLocked) Modifier.alpha(0.42f) else Modifier) {
                                OpticsDeck(
                                    spec = currentSpec,
                                    colors = colors,
                                    onRequestFillColorPicker = {
                                        if (!currentSpec.isLocked) showFillColorPicker = true
                                    },
                                    onRequestBorderColorPicker = {
                                        if (!currentSpec.isLocked) showBorderColorPicker = true
                                    },
                                    onUpdateSpec = { transform ->
                                        if (!currentSpec.isLocked) currentSpec = transform(currentSpec)
                                    }
                                )
                            }
                        }
                        2 -> {
                            if (currentSpec.isLocked) {
                                LockedPresetBanner(
                                    recipeName = currentSpec.recipe,
                                    onDuplicateAndCustomize = {
                                        currentSpec = currentSpec.copy(recipe = PillRecipe.CUSTOM)
                                    }
                                )
                            }
                            Box(modifier = if (currentSpec.isLocked) Modifier.alpha(0.42f) else Modifier) {
                                DepthDeck(
                                    spec = currentSpec,
                                    onUpdateSpec = { transform ->
                                        if (!currentSpec.isLocked) currentSpec = transform(currentSpec)
                                    }
                                )
                            }
                        }
                        3 -> {
                            if (currentSpec.isLocked) {
                                LockedPresetBanner(
                                    recipeName = currentSpec.recipe,
                                    onDuplicateAndCustomize = {
                                        currentSpec = currentSpec.copy(recipe = PillRecipe.CUSTOM)
                                    }
                                )
                            }
                            Box(modifier = if (currentSpec.isLocked) Modifier.alpha(0.42f) else Modifier) {
                                ShapeDeck(
                                    spec = currentSpec,
                                    onUpdateSpec = { transform ->
                                        if (!currentSpec.isLocked) currentSpec = transform(currentSpec)
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 5. Bottom Action Bar with Cancel & Apply
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                            .background(colors.playerAccent)
                            .clickable {
                                TactileHaptics.click(view, context)
                                if (onApplyMaster != null) {
                                    onApplyMaster(currentSpec, isMasterPillsOn)
                                } else {
                                    onApply(currentSpec)
                                }
                                onDismiss()
                            }
                            .padding(horizontal = 22.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            text = if (isMasterDesigner) "Apply Theme" else "Apply Pill",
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

    if (showFillColorPicker) {
        val currentHex = String.format("#%06X", (0xFFFFFF and currentSpec.fillColor.toArgb()))
        MaterialColorPickerDialog(
            title = "Pill Surface Tint Color",
            subtitle = "Choose glass base color and tint tone.",
            initialHex = currentHex,
            defaultColor = currentSpec.fillColor,
            previewMode = ColorPickerPreviewMode.ACCENT,
            onColorSelected = { hexStr ->
                runCatching {
                    val parsed = Color(android.graphics.Color.parseColor(hexStr))
                    currentSpec = currentSpec.copy(fillColor = parsed)
                }
                showFillColorPicker = false
            },
            onDismiss = { showFillColorPicker = false }
        )
    }

    if (showBorderColorPicker) {
        val currentHex = if (currentSpec.borderColor == Color.Transparent) "#FFFFFF" else {
            String.format("#%06X", (0xFFFFFF and currentSpec.borderColor.toArgb()))
        }
        MaterialColorPickerDialog(
            title = "Pill Rim Border Color",
            subtitle = "Choose specular highlight and rim border color.",
            initialHex = currentHex,
            defaultColor = currentSpec.borderColor,
            previewMode = ColorPickerPreviewMode.ACCENT,
            onColorSelected = { hexStr ->
                runCatching {
                    val parsed = Color(android.graphics.Color.parseColor(hexStr))
                    currentSpec = currentSpec.copy(borderColor = parsed)
                }
                showBorderColorPicker = false
            },
            onDismiss = { showBorderColorPicker = false }
        )
    }

    if (showActiveGlowColorPicker) {
        val currentColor = StudioActiveStateResolver.resolvePillActiveColor(
            spec = currentSpec,
            themeAccent = colors.playerAccent
        )
        val currentHex = currentSpec.activeColorHex?.takeIf { it.isNotBlank() }
            ?: String.format("#%06X", (0xFFFFFF and currentColor.toArgb()))
        MaterialColorPickerDialog(
            title = "Pill Active Glow Color",
            subtitle = "Choose the illuminated fill, border, and halo color when active.",
            initialHex = currentHex,
            defaultColor = colors.playerAccent,
            previewMode = ColorPickerPreviewMode.ACCENT,
            onColorSelected = { hexStr ->
                currentSpec = currentSpec.copy(
                    activeColorMode = StudioActiveColorMode.CUSTOM,
                    activeColorHex = hexStr
                )
                showActiveGlowColorPicker = false
            },
            onDismiss = { showActiveGlowColorPicker = false }
        )
    }
}

@Composable
private fun ActiveGlowSection(
    spec: PillSpec,
    colors: com.freedom.player.core.ui.FreedomColors,
    isLocked: Boolean,
    onToggleGlow: (Boolean) -> Unit,
    onSelectColorMode: (String) -> Unit,
    onRequestCustomColor: () -> Unit,
    onUpdateLockedIntensity: ((PillSpec) -> PillSpec) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f, fill = false)) {
                BasicText(
                    text = "Active State & Pill Glow",
                    style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                BasicText(
                    text = if (spec.activeGlowEnabled) "Pill illuminates when active" else "Calm container (use icon indicators)",
                    style = TextStyle(color = Color(0xFF94A3B8), fontSize = 11.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .testTag("active_glow_toggle")
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (spec.activeGlowEnabled) colors.playerAccent else Color.White.copy(alpha = 0.12f))
                    .clickable { onToggleGlow(!spec.activeGlowEnabled) }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                BasicText(
                    text = if (spec.activeGlowEnabled) "ON" else "OFF",
                    style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
            }
        }

        if (spec.activeGlowEnabled) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                BasicText(
                    text = "Active Glow Color",
                    style = TextStyle(color = Color(0xFFCBD5E1), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val colorModes = listOf(
                    StudioActiveColorMode.THEME_ACCENT to ("Theme Accent" to colors.playerAccent),
                    StudioActiveColorMode.ICE_BLUE to ("Ice Blue" to StudioActiveStateResolver.ICE_BLUE),
                    StudioActiveColorMode.WHITE to ("White" to Color.White),
                    StudioActiveColorMode.AMBER to ("Amber" to StudioActiveStateResolver.AMBER),
                    StudioActiveColorMode.RED to ("Signal Red" to StudioActiveStateResolver.SIGNAL_RED),
                    StudioActiveColorMode.CUSTOM to (
                        "Custom..." to StudioActiveStateResolver.parseHexColor(spec.activeColorHex, colors.playerAccent)
                    )
                )
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    colorModes.forEach { (modeKey, labelAndColor) ->
                        val (label, swatchColor) = labelAndColor
                        val isSelected = spec.activeColorMode == modeKey
                        Box(
                            modifier = Modifier
                                .testTag("active_glow_color_$modeKey")
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) colors.playerAccent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f))
                                .border(
                                    1.dp,
                                    if (isSelected) colors.playerAccent else Color.White.copy(alpha = 0.12f),
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    if (modeKey == StudioActiveColorMode.CUSTOM) {
                                        onRequestCustomColor()
                                    } else {
                                        onSelectColorMode(modeKey)
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(0.75.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                                )
                                BasicText(
                                    text = label,
                                    style = TextStyle(
                                        color = if (isSelected) Color.White else Color(0xFFCBD5E1),
                                        fontSize = 11.sp,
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

            Column(
                modifier = if (isLocked) Modifier.alpha(0.45f) else Modifier,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExpressiveSliderRow(
                    label = "Active Glow Fill Opacity",
                    valueText = "${(spec.activeFillAlpha * 100f).roundToInt()}%",
                    fraction = spec.activeFillAlpha.coerceIn(0f, 1f),
                    onFractionChange = { frac ->
                        onUpdateLockedIntensity { it.copy(activeFillAlpha = frac.coerceIn(0f, 1f)) }
                    }
                )
                ExpressiveSliderRow(
                    label = "Active Glow Border Opacity",
                    valueText = "${(spec.activeBorderAlpha * 100f).roundToInt()}%",
                    fraction = spec.activeBorderAlpha.coerceIn(0f, 1f),
                    onFractionChange = { frac ->
                        onUpdateLockedIntensity { it.copy(activeBorderAlpha = frac.coerceIn(0f, 1f)) }
                    }
                )
                ExpressiveSliderRow(
                    label = "Outer Halo Blur",
                    valueText = "${spec.activeGlowRadiusDp.roundToInt()} dp",
                    fraction = (spec.activeGlowRadiusDp / 20f).coerceIn(0f, 1f),
                    onFractionChange = { frac ->
                        onUpdateLockedIntensity { it.copy(activeGlowRadiusDp = (frac * 20f).coerceIn(0f, 20f)) }
                    }
                )
            }
        }
    }
}

// -------------------------------------------------------------------------------------
// Sub-Decks for the 4 M3 Expressive Tabs
// -------------------------------------------------------------------------------------

@Composable
private fun LockedPresetBanner(
    recipeName: String,
    onDuplicateAndCustomize: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFF59E0B).copy(alpha = 0.12f))
            .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f, fill = false)
        ) {
            BasicText(text = "🔒", style = TextStyle(fontSize = 13.sp))
            BasicText(
                text = PillRecipe.getRecipeDisplayName(recipeName),
                style = TextStyle(
                    color = Color(0xFFFDE68A),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(Color(0xFFF59E0B))
                .clickable { onDuplicateAndCustomize() }
                .padding(horizontal = 10.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            BasicText(
                text = "🔓 Duplicate",
                style = TextStyle(
                    color = Color.Black,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

@Composable
private fun CategoryAccordionHeader(
    icon: String,
    title: String,
    badgeText: String,
    badgeColor: Color,
    isExpanded: Boolean,
    onToggle: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
            .clickable { onToggle() }
            .padding(horizontal = 14.dp, vertical = 11.dp)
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
                BasicText(
                    text = icon,
                    style = TextStyle(fontSize = 15.sp)
                )
                BasicText(
                    text = title,
                    style = TextStyle(
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(badgeColor.copy(alpha = 0.18f))
                        .border(1.dp, badgeColor.copy(alpha = 0.40f), CircleShape)
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    BasicText(
                        text = badgeText,
                        style = TextStyle(
                            color = badgeColor,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }

                BasicText(
                    text = if (isExpanded) "▲" else "▼",
                    style = TextStyle(
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

@Composable
private fun SubcategoryHeader(
    title: String,
    countLabel: String,
    isExpanded: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF22222C))
            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(10.dp))
            .clickable { onToggle() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f, fill = false)
        ) {
            BasicText(
                text = title,
                style = TextStyle(
                    color = Color(0xFFE2E8F0),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .padding(horizontal = 7.dp, vertical = 1.5.dp)
            ) {
                BasicText(
                    text = countLabel,
                    style = TextStyle(
                        color = Color(0xFF94A3B8),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }
            BasicText(
                text = if (isExpanded) "▲" else "▼",
                style = TextStyle(
                    color = Color(0xFF94A3B8),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

private data class PillPresetCatalogItem(
    val id: String,
    val group: String, // "apple", "android", "custom"
    val title: String,
    val subtitle: String,
    val isLocked: Boolean,
    val isDefault: Boolean = false
)

@Composable
private fun PresetVisualSwatchCard(
    item: PillPresetCatalogItem,
    isSelected: Boolean,
    isModified: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val previewSpec = remember(item.id) { PillRecipe.fromId(item.id) }
    val activeBorderColor = when {
        !isSelected -> Color.White.copy(alpha = 0.08f)
        item.isLocked -> Color(0xFFF59E0B)
        isModified -> Color(0xFFF59E0B)
        else -> Color(0xFF38BDF8)
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) Color(0xFF1E293B) else Color.White.copy(alpha = 0.03f))
            .border(if (isSelected) 1.5.dp else 1.dp, activeBorderColor, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(7.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Split Night / Daylight mini swatch with real miniature FreedomPills
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(8.dp))
                .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(8.dp))
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(Color(0xFF090B10))
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(Color(0xFFDCE3EC))
                )
            }

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val miniDiscSpec = previewSpec.copy(
                    heightDp = 24f,
                    widthDp = 24f,
                    paddingHDp = 0f,
                    paddingVDp = 0f,
                    shadowBlurDp = 4f
                )
                FreedomPill(spec = miniDiscSpec, hasPill = true) {
                    val fg = LocalFreedomPillContentColor.current
                    BasicText(
                        text = "▶",
                        style = TextStyle(color = fg, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    )
                }
                val miniCapSpec = previewSpec.copy(
                    heightDp = 22f,
                    widthDp = null,
                    paddingHDp = 7f,
                    paddingVDp = 0f,
                    shadowBlurDp = 4f
                )
                FreedomPill(spec = miniCapSpec, hasPill = true) {
                    val fg = LocalFreedomPillContentColor.current
                    BasicText(
                        text = "1.5x",
                        style = TextStyle(color = fg, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }

            if (item.isDefault) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(3.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF10B981))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    BasicText(
                        text = "DEFAULT",
                        style = TextStyle(color = Color.Black, fontSize = 7.5.sp, fontWeight = FontWeight.ExtraBold)
                    )
                }
            }

            if (isSelected) {
                val badgeBg = if (item.isLocked || isModified) Color(0xFFF59E0B) else Color(0xFF38BDF8)
                val badgeTxt = if (isModified) "EDITED" else "ACTIVE"
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(3.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(badgeBg)
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    BasicText(
                        text = badgeTxt,
                        style = TextStyle(color = Color.Black, fontSize = 7.5.sp, fontWeight = FontWeight.ExtraBold)
                    )
                }
            } else {
                BasicText(
                    text = if (item.isLocked) "🔒" else "✎",
                    style = TextStyle(
                        color = if (item.isLocked) Color.White.copy(alpha = 0.75f) else Color(0xFF38BDF8),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            BasicText(
                text = item.title,
                style = TextStyle(
                    color = if (isSelected) Color.White else Color(0xFFE2E8F0),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            BasicText(
                text = item.subtitle,
                style = TextStyle(
                    color = Color(0xFF94A3B8),
                    fontSize = 9.5.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PresetsDeck(
    currentSpec: PillSpec,
    onSelectRecipe: (String) -> Unit
) {
    val catalog = remember {
        listOf(
            // Apple (6)
            PillPresetCatalogItem(PillRecipe.LEGIT_APPLE_DEFAULT, "apple", " System Glass", "Neutral frosted • 24dp", isLocked = true, isDefault = true),
            PillPresetCatalogItem(PillRecipe.LEGIT_APPLE_DARK, "apple", " Dark Tint", "Bright & snow scenes", isLocked = true),
            PillPresetCatalogItem(PillRecipe.LEGIT_APPLE_LIGHT, "apple", " Light Glass", "Daylight • dark ink", isLocked = true),
            PillPresetCatalogItem(PillRecipe.LEGIT_APPLE_THICK, "apple", " Thick Material", "Heavy 40dp frost", isLocked = true),
            PillPresetCatalogItem(PillRecipe.LEGIT_APPLE_THIN, "apple", " Thin Material", "Subtle 14dp • speed", isLocked = true),
            PillPresetCatalogItem(PillRecipe.LEGIT_APPLE_LIQUID, "apple", " iOS 26 Liquid", "Dual specular rim", isLocked = true),
            // Android (9)
            PillPresetCatalogItem(PillRecipe.LEGIT_ANDROID_SCRIM, "android", "🤖 Classic Scrim", "60% dark • zero blur", isLocked = true),
            PillPresetCatalogItem(PillRecipe.LEGIT_ANDROID_OUTLINE, "android", "🤖 Outlined Scrim", "Crisp white 70% rim", isLocked = true),
            PillPresetCatalogItem(PillRecipe.LEGIT_ANDROID_SOFT_SCRIM, "android", "🤖 Soft Status Chip", "40% dark • airy", isLocked = true),
            PillPresetCatalogItem(PillRecipe.LEGIT_ANDROID_FROST_DARK, "android", "🤖 Dark Frost", "Dark acrylic frost", isLocked = true),
            PillPresetCatalogItem(PillRecipe.LEGIT_ANDROID_FROST_LIGHT, "android", "🤖 Light Frost", "Bright frost • dark ink", isLocked = true),
            PillPresetCatalogItem(PillRecipe.LEGIT_ANDROID_ONEUI, "android", "🤖 One UI Acrylic", "Samsung squircle frost", isLocked = true),
            PillPresetCatalogItem(PillRecipe.LEGIT_ANDROID_M3_TONAL, "android", "🤖 M3 Tonal", "Plum tonal container", isLocked = true),
            PillPresetCatalogItem(PillRecipe.LEGIT_ANDROID_M3_EFAB, "android", "🤖 M3 Extended FAB", "Lavender • dark ink", isLocked = true),
            PillPresetCatalogItem(PillRecipe.LEGIT_ANDROID_M3_TOOLBAR, "android", "🤖 M3 Expressive", "Charcoal toolbar", isLocked = true),
            // Editable Custom + Acrylic (12)
            PillPresetCatalogItem(PillRecipe.ACRYLIC_DARK, "custom", "🧊 Dark Acrylic", "Fine 6% grain • frosted", isLocked = false),
            PillPresetCatalogItem(PillRecipe.ACRYLIC_LIGHT, "custom", "🧊 Light Acrylic", "6% grain • dark ink", isLocked = false),
            PillPresetCatalogItem(PillRecipe.ACRYLIC_SMOKED, "custom", "🧊 Smoked Acrylic", "8% matte squircle", isLocked = false),
            PillPresetCatalogItem(PillRecipe.INFUSE_CINEMA, "custom", "🎬 Infuse Cinema", "70% onyx • 1dp rim", isLocked = false),
            PillPresetCatalogItem(PillRecipe.PITCH_BLACK_OLED, "custom", "⬛ Pitch Black OLED", "Pure #000 • zero bleed", isLocked = false),
            PillPresetCatalogItem(PillRecipe.MIDNIGHT_SLATE, "custom", "🌌 Midnight Slate", "Navy + cyan rim", isLocked = false),
            PillPresetCatalogItem(PillRecipe.IOS_AVPLAYER, "custom", " iOS Glass", "45% dark • editable", isLocked = false),
            PillPresetCatalogItem(PillRecipe.FROSTED_WHITE, "custom", "❄ Frosted White", "Light acrylic • rim", isLocked = false),
            PillPresetCatalogItem(PillRecipe.SAMSUNG_ONE_UI, "custom", "📱 One UI Studio", "Organic squircle", isLocked = false),
            PillPresetCatalogItem(PillRecipe.YOUTUBE_HUD, "custom", "▶ YouTube HUD", "82% charcoal • clean", isLocked = false),
            PillPresetCatalogItem(PillRecipe.MX_COMPACT_BADGE, "custom", "⚡ MX Compact", "Dense 22dp badge", isLocked = false),
            PillPresetCatalogItem(PillRecipe.HAIRLINE_WIREFRAME, "custom", "⭕ Wireframe", "Clear • 1dp outline", isLocked = false)
        )
    }

    var selectedFilter by remember { mutableStateOf("all") }
    val filtered = remember(selectedFilter, catalog) {
        if (selectedFilter == "all") catalog else catalog.filter { it.group == selectedFilter }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Single flat filter chip strip (replaces nested accordions)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "all" to "All (${catalog.size})",
                "apple" to " Apple (6)",
                "android" to "🤖 Android (9)",
                "custom" to "⚙ Editable (12)"
            ).forEach { (filterId, label) ->
                val isActiveFilter = selectedFilter == filterId
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (isActiveFilter) Color.White else Color.White.copy(alpha = 0.08f))
                        .border(
                            1.dp,
                            if (isActiveFilter) Color.White else Color.White.copy(alpha = 0.12f),
                            CircleShape
                        )
                        .clickable { selectedFilter = filterId }
                        .padding(horizontal = 11.dp, vertical = 6.dp)
                ) {
                    BasicText(
                        text = label,
                        style = TextStyle(
                            color = if (isActiveFilter) Color(0xFF0F172A) else Color(0xFFCBD5E1),
                            fontSize = 11.sp,
                            fontWeight = if (isActiveFilter) FontWeight.Bold else FontWeight.Medium
                        ),
                        maxLines = 1
                    )
                }
            }
        }

        // 2-Column Visual Swatch Grid
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            filtered.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { item ->
                        val isSelected = currentSpec.recipe == item.id
                        val isModified = isSelected && !item.isLocked && currentSpec.isModifiedFrom(PillRecipe.fromId(item.id))
                        PresetVisualSwatchCard(
                            item = item,
                            isSelected = isSelected,
                            isModified = isModified,
                            modifier = Modifier.weight(1f),
                            onClick = { onSelectRecipe(item.id) }
                        )
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/**
 * Reusable Color Swatch Selector Row with live HEX display and direct Color Picker launcher.
 */
@Composable
private fun SwatchSelectorRow(
    title: String,
    selectedColor: Color,
    swatches: List<Pair<String, Color>>,
    onSelectColor: (Color) -> Unit,
    onOpenCustomPicker: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                text = title,
                style = TextStyle(
                    color = Color(0xFFE2E8F0),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium
                )
            )

            // Current HEX badge
            val hexText = if (selectedColor == Color.Transparent) "NONE" else {
                String.format("#%06X", (0xFFFFFF and selectedColor.toArgb()))
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                BasicText(
                    text = hexText,
                    style = TextStyle(
                        color = Color(0xFF38BDF8),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                swatches.forEach { (_, color) ->
                    val isSelected = if (color == Color.Transparent) {
                        selectedColor == Color.Transparent
                    } else {
                        (selectedColor.toArgb() and 0xFFFFFF) == (color.toArgb() and 0xFFFFFF)
                    }

                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(if (color == Color.Transparent) Color.Black.copy(alpha = 0.3f) else color)
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.20f),
                                shape = CircleShape
                            )
                            .clickable { onSelectColor(color) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (color == Color.Transparent) {
                            BasicText(
                                text = "✕",
                                style = TextStyle(color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            )
                        } else if (isSelected) {
                            val isLight = android.graphics.Color.luminance(color.toArgb()) > 0.5f
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (isLight) Color.Black else Color.White)
                            )
                        }
                    }
                }
            }

            // Custom Color Wheel Picker button
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                    .clickable { onOpenCustomPicker() }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                BasicText(
                    text = "🎨 Custom",
                    style = TextStyle(
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
        }
    }
}

@Composable
private fun OpticsDeck(
    spec: PillSpec,
    colors: com.freedom.player.core.ui.FreedomColors,
    onRequestFillColorPicker: () -> Unit,
    onRequestBorderColorPicker: () -> Unit,
    onUpdateSpec: ((PillSpec) -> PillSpec) -> Unit
) {
    val fillSwatches = listOf(
        "Frosted White" to Color(0xFFFFFFFF),
        "Apple Obsidian" to Color(0xFF1C1C1E),
        "Infuse Onyx" to Color(0xFF0F0F12),
        "Pitch Black" to Color(0xFF000000),
        "Midnight Navy" to Color(0xFF0F172A),
        "Slate Charcoal" to Color(0xFF1E293B),
        "Crimson Red" to Color(0xFFDC2626),
        "Amber Gold" to Color(0xFFF59E0B),
        "Emerald" to Color(0xFF10B981),
        "Sky Cyan" to Color(0xFF0284C7),
        "Purple" to Color(0xFF7C3AED)
    )

    val borderSwatches = listOf(
        "Specular White" to Color(0xFFFFFFFF),
        "Soft Silver" to Color(0xFF94A3B8),
        "Electric Cyan" to Color(0xFF38BDF8),
        "Player Accent" to colors.playerAccent,
        "No Rim" to Color.Transparent
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Surface Fill Color Swatches + Custom Picker
        SwatchSelectorRow(
            title = "Glass Surface Tint & Fill",
            selectedColor = spec.fillColor,
            swatches = fillSwatches,
            onSelectColor = { newColor -> onUpdateSpec { it.copy(fillColor = newColor) } },
            onOpenCustomPicker = onRequestFillColorPicker
        )

        ExpressiveSliderRow(
            label = "Surface Top Sheen Opacity",
            valueText = "${(spec.bgTopAlpha * 100f).roundToInt()}%",
            fraction = spec.bgTopAlpha.coerceIn(0f, 1f),
            onFractionChange = { frac ->
                onUpdateSpec { it.copy(bgTopAlpha = frac.coerceIn(0f, 1f)) }
            }
        )

        ExpressiveSliderRow(
            label = "Surface Bottom Shade Opacity",
            valueText = "${(spec.bgBottomAlpha * 100f).roundToInt()}%",
            fraction = spec.bgBottomAlpha.coerceIn(0f, 1f),
            onFractionChange = { frac ->
                onUpdateSpec { it.copy(bgBottomAlpha = frac.coerceIn(0f, 1f)) }
            }
        )

        // 2. Specular Rim Border Swatches + Custom Picker
        SwatchSelectorRow(
            title = "Specular Rim Light & Border",
            selectedColor = if (spec.borderWidthDp <= 0f) Color.Transparent else spec.borderColor,
            swatches = borderSwatches,
            onSelectColor = { newBorderColor ->
                if (newBorderColor == Color.Transparent) {
                    onUpdateSpec { it.copy(borderWidthDp = 0f, borderColor = Color.Transparent) }
                } else {
                    onUpdateSpec { it.copy(borderColor = newBorderColor, borderWidthDp = if (it.borderWidthDp <= 0f) 0.75f else it.borderWidthDp) }
                }
            },
            onOpenCustomPicker = onRequestBorderColorPicker
        )

        ExpressiveSliderRow(
            label = "Specular Top Rim Alpha",
            valueText = "${(spec.borderTopAlpha * 100f).roundToInt()}%",
            fraction = spec.borderTopAlpha.coerceIn(0f, 1f),
            onFractionChange = { frac ->
                onUpdateSpec { it.copy(borderTopAlpha = frac.coerceIn(0f, 1f)) }
            }
        )

        ExpressiveSliderRow(
            label = "Bottom Rim Fade Alpha",
            valueText = "${(spec.borderBottomAlpha * 100f).roundToInt()}%",
            fraction = spec.borderBottomAlpha.coerceIn(0f, 1f),
            onFractionChange = { frac ->
                onUpdateSpec { it.copy(borderBottomAlpha = frac.coerceIn(0f, 1f)) }
            }
        )

        ExpressiveSliderRow(
            label = "Rim Stroke Thickness",
            valueText = String.format("%.2f dp", spec.borderWidthDp),
            fraction = (spec.borderWidthDp / 3.0f).coerceIn(0f, 1f),
            onFractionChange = { frac ->
                onUpdateSpec { it.copy(borderWidthDp = (frac * 3.0f).coerceIn(0f, 3.0f)) }
            }
        )

        // 3. Acrylic Frost & Grain Texture
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f, fill = false)) {
                BasicText(
                    text = "Acrylic Frost & Micro-Grain",
                    style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                )
                BasicText(
                    text = "Diffuse frost veil + physical micro-grain texture",
                    style = TextStyle(color = Color(0xFF94A3B8), fontSize = 11.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (spec.isFrostedGlass) Color(0xFF0284C7) else Color.White.copy(alpha = 0.12f))
                    .clickable { onUpdateSpec { it.copy(isFrostedGlass = !it.isFrostedGlass) } }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                BasicText(
                    text = if (spec.isFrostedGlass) "ON" else "OFF",
                    style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                )
            }
        }

        // Quick Acrylic Grain Texture Chips + Continuous Slider (0% - 15%)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.04f))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    text = "Acrylic Grain Texture",
                    style = TextStyle(color = Color(0xFFE2E8F0), fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    BasicText(
                        text = "${(spec.acrylicGrainAlpha * 100f).roundToInt()}%",
                        style = TextStyle(color = Color(0xFF38BDF8), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    0.0f to "Smooth (0%)",
                    0.05f to "Fine (5%)",
                    0.10f to "Matte (10%)"
                ).forEach { (presetAlpha, label) ->
                    val isChipSelected = kotlin.math.abs(spec.acrylicGrainAlpha - presetAlpha) < 0.006f
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isChipSelected) Color(0xFF0284C7) else Color.White.copy(alpha = 0.08f))
                            .clickable { onUpdateSpec { it.copy(acrylicGrainAlpha = presetAlpha) } }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            text = label,
                            style = TextStyle(
                                color = if (isChipSelected) Color.White else Color(0xFF94A3B8),
                                fontSize = 10.5.sp,
                                fontWeight = if (isChipSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        ExpressiveSliderRow(
            label = "Grain Intensity (Fine → Matte)",
            valueText = "${(spec.acrylicGrainAlpha * 100f).roundToInt()}%",
            fraction = (spec.acrylicGrainAlpha / 0.15f).coerceIn(0f, 1f),
            onFractionChange = { frac ->
                onUpdateSpec { it.copy(acrylicGrainAlpha = (frac * 0.15f).coerceIn(0f, 0.15f)) }
            }
        )

        ExpressiveSliderRow(
            label = "Frost Veil Depth",
            valueText = "${spec.blurRadiusDp.roundToInt()} dp",
            fraction = (spec.blurRadiusDp / 32f).coerceIn(0f, 1f),
            onFractionChange = { frac ->
                onUpdateSpec { it.copy(blurRadiusDp = (frac * 32f).coerceIn(0f, 32f)) }
            }
        )

        ExpressiveSliderRow(
            label = "Tint Vibrancy Boost",
            valueText = String.format("%.2fx", spec.saturationBoost),
            fraction = ((spec.saturationBoost - 1.0f) / 1.0f).coerceIn(0f, 1f),
            onFractionChange = { frac ->
                onUpdateSpec { it.copy(saturationBoost = 1.0f + (frac * 1.0f)) }
            }
        )

        // Foreground Icon & Text Contrast
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.04f))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BasicText(
                text = "Icon & Text Contrast",
                style = TextStyle(color = Color(0xFFE2E8F0), fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    null to "Auto-Contrast",
                    Color.White to "White",
                    Color(0xFF111111) to "Dark #111"
                ).forEach { (fgColor, label) ->
                    val isSelected = spec.contentColor == fgColor
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) Color(0xFF0284C7) else Color.White.copy(alpha = 0.08f))
                            .clickable { onUpdateSpec { it.copy(contentColor = fgColor) } }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            text = label,
                            style = TextStyle(
                                color = if (isSelected) Color.White else Color(0xFF94A3B8),
                                fontSize = 10.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DepthDeck(
    spec: PillSpec,
    onUpdateSpec: ((PillSpec) -> PillSpec) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ExpressiveSliderRow(
            label = "Floating Elevation",
            valueText = "${spec.shadowElevationDp.roundToInt()} dp",
            fraction = (spec.shadowElevationDp / 16f).coerceIn(0f, 1f),
            onFractionChange = { frac ->
                onUpdateSpec { it.copy(shadowElevationDp = (frac * 16f).coerceIn(0f, 16f)) }
            }
        )

        ExpressiveSliderRow(
            label = "Ambient Shadow Spread",
            valueText = "${spec.shadowBlurDp.roundToInt()} dp",
            fraction = (spec.shadowBlurDp / 24f).coerceIn(0f, 1f),
            onFractionChange = { frac ->
                onUpdateSpec { it.copy(shadowBlurDp = (frac * 24f).coerceIn(1f, 24f)) }
            }
        )

        ExpressiveSliderRow(
            label = "Shadow Darkness",
            valueText = "${(spec.shadowAlpha * 100f).roundToInt()}%",
            fraction = spec.shadowAlpha.coerceIn(0f, 1f),
            onFractionChange = { frac ->
                onUpdateSpec { it.copy(shadowAlpha = frac.coerceIn(0f, 1f)) }
            }
        )

        ExpressiveSliderRow(
            label = "Downward Light Offset",
            valueText = "${spec.shadowOffsetYDp.roundToInt()} dp",
            fraction = (spec.shadowOffsetYDp / 8f).coerceIn(0f, 1f),
            onFractionChange = { frac ->
                onUpdateSpec { it.copy(shadowOffsetYDp = (frac * 8f).coerceIn(0f, 8f)) }
            }
        )
    }
}

@Composable
private fun ShapeDeck(
    spec: PillSpec,
    onUpdateSpec: ((PillSpec) -> PillSpec) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Shape Archetype Selector
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.04f))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            BasicText(
                text = "Shape Archetype",
                style = TextStyle(
                    color = Color(0xFFE2E8F0),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium
                )
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val shapes = listOf(
                    PillShape.STADIUM to "Stadium",
                    PillShape.SQUIRCLE to "Squircle",
                    PillShape.ROUNDED_RECT to "Rounded",
                    PillShape.CIRCLE to "Circle"
                )
                shapes.forEach { (shape, name) ->
                    val isSelected = spec.shape == shape
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) Color(0xFF0284C7) else Color.White.copy(alpha = 0.08f))
                            .clickable { onUpdateSpec { it.copy(shape = shape) } }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            text = name,
                            style = TextStyle(
                                color = if (isSelected) Color.White else Color(0xFF94A3B8),
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // 2. Action Disc Breathing Room (2x2 Grid of visual cards with miniature preview discs)
        DiscMarginGrid(
            currentMarginDp = spec.discMarginDp,
            onSelectMargin = { selectedMargin ->
                onUpdateSpec { it.copy(discMarginDp = selectedMargin) }
            }
        )

        // 3. Continuous 1dp Stepper & Slider (Range: 2dp to 16dp)
        StepperSliderRow(
            label = "Disc Rim Margin",
            currentValue = spec.discMarginDp.roundToInt().coerceIn(2, 16),
            minValue = 2,
            maxValue = 16,
            onValueChange = { newVal ->
                onUpdateSpec { it.copy(discMarginDp = newVal.toFloat()) }
            }
        )

        // 4. Capsule & Stadium Geometry Controls
        ExpressiveSliderRow(
            label = "Pill Height (Capsule)",
            valueText = "${(spec.heightDp ?: 36f).roundToInt()} dp",
            fraction = (((spec.heightDp ?: 36f) - 20f) / 34f).coerceIn(0f, 1f),
            onFractionChange = { frac ->
                onUpdateSpec { it.copy(heightDp = 20f + (frac * 34f)) }
            }
        )

        ExpressiveSliderRow(
            label = "Horizontal Padding",
            valueText = "${spec.paddingHDp.roundToInt()} dp",
            fraction = (spec.paddingHDp / 28f).coerceIn(0f, 1f),
            onFractionChange = { frac ->
                onUpdateSpec { it.copy(paddingHDp = (frac * 28f).coerceIn(0f, 28f)) }
            }
        )

        ExpressiveSliderRow(
            label = "Vertical Padding",
            valueText = "${spec.paddingVDp.roundToInt()} dp",
            fraction = (spec.paddingVDp / 14f).coerceIn(0f, 1f),
            onFractionChange = { frac ->
                onUpdateSpec { it.copy(paddingVDp = (frac * 14f).coerceIn(0f, 14f)) }
            }
        )

        ExpressiveSliderRow(
            label = "Corner Curvature",
            valueText = "${spec.cornerRadiusDp.roundToInt()} dp",
            fraction = (spec.cornerRadiusDp / 28f).coerceIn(0f, 1f),
            onFractionChange = { frac ->
                onUpdateSpec { it.copy(cornerRadiusDp = (frac * 28f).coerceIn(0f, 28f)) }
            }
        )

        ExpressiveSliderRow(
            label = "Inner Content Spacing",
            valueText = "${spec.contentSpacingDp.roundToInt()} dp",
            fraction = (spec.contentSpacingDp / 16f).coerceIn(0f, 1f),
            onFractionChange = { frac ->
                onUpdateSpec { it.copy(contentSpacingDp = (frac * 16f).coerceIn(1f, 16f)) }
            }
        )
    }
}

/**
 * 2x2 Grid of visual action disc breathing room preset cards with physical miniature discs.
 */
@Composable
private fun DiscMarginGrid(
    currentMarginDp: Float,
    onSelectMargin: (Float) -> Unit
) {
    val roundedMargin = currentMarginDp.roundToInt()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column {
            BasicText(
                text = "Action Disc Breathing Room",
                style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            )
            BasicText(
                text = "Radial margin between icon and circular glass disc rim",
                style = TextStyle(color = Color(0xFF94A3B8), fontSize = 11.sp)
            )
        }

        val cards = listOf(
            Triple("Compact", 4f, "4 dp"),
            Triple("Balanced", 7f, "7 dp • Default"),
            Triple("Airy", 10f, "10 dp"),
            Triple("Custom", roundedMargin.toFloat(), "$roundedMargin dp")
        )

        // 2x2 Grid: Row 1 (Compact, Balanced) & Row 2 (Airy, Custom)
        for (rowIndex in 0..1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (colIndex in 0..1) {
                    val cardIndex = rowIndex * 2 + colIndex
                    val (title, marginVal, badgeText) = cards[cardIndex]
                    val isDefault = cardIndex == 1 // Balanced is Default
                    val isCustomCard = cardIndex == 3
                    val isSelected = if (isCustomCard) {
                        roundedMargin != 4 && roundedMargin != 7 && roundedMargin != 10
                    } else {
                        roundedMargin == marginVal.roundToInt()
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isSelected) Color(0xFF1E293B)
                                else if (isDefault) Color(0xFF0F1E36)
                                else Color.White.copy(alpha = 0.03f)
                            )
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) Color(0xFF38BDF8)
                                        else if (isDefault) Color(0xFF0284C7).copy(alpha = 0.60f)
                                        else Color.White.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                onSelectMargin(marginVal)
                            }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Mini preview stage with physical miniature glass disc
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF080A10)),
                            contentAlignment = Alignment.Center
                        ) {
                            val miniDiscDp = (14f + (2f * marginVal)).coerceIn(18f, 42f)
                            Box(
                                modifier = Modifier
                                    .size(miniDiscDp.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) Color(0xFF0284C7).copy(alpha = 0.35f)
                                        else if (isDefault) Color(0xFF0284C7).copy(alpha = 0.20f)
                                        else Color.White.copy(alpha = 0.10f)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) Color(0xFF38BDF8)
                                                else if (isDefault) Color(0xFF38BDF8).copy(alpha = 0.65f)
                                                else Color.White.copy(alpha = 0.22f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(
                                    text = "▶",
                                    style = TextStyle(
                                        color = if (isSelected || isDefault) Color(0xFF38BDF8) else Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        BasicText(
                            text = title,
                            style = TextStyle(
                                color = if (isSelected) Color(0xFF38BDF8)
                                        else if (isDefault) Color(0xFF93C5FD)
                                        else Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    if (isSelected) Color(0xFF38BDF8).copy(alpha = 0.20f)
                                    else if (isDefault) Color(0xFF0284C7).copy(alpha = 0.25f)
                                    else Color.White.copy(alpha = 0.08f)
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            BasicText(
                                text = badgeText,
                                style = TextStyle(
                                    color = if (isSelected) Color(0xFF38BDF8)
                                            else if (isDefault) Color(0xFF60A5FA)
                                            else Color(0xFF94A3B8),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tactical 1dp Stepper & Slider Row for precise margin control.
 */
@Composable
private fun StepperSliderRow(
    label: String,
    currentValue: Int,
    minValue: Int = 2,
    maxValue: Int = 16,
    onValueChange: (Int) -> Unit
) {
    val currentOnValueChange by rememberUpdatedState(onValueChange)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                text = label,
                style = TextStyle(
                    color = Color(0xFFE2E8F0),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium
                )
            )

            // Value badge pill
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                BasicText(
                    text = "$currentValue dp",
                    style = TextStyle(
                        color = Color(0xFF38BDF8),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val fraction = ((currentValue - minValue).toFloat() / (maxValue - minValue).toFloat()).coerceIn(0f, 1f)

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            val steppedVal = (minValue + (frac * (maxValue - minValue)).roundToInt()).coerceIn(minValue, maxValue)
                            currentOnValueChange(steppedVal)
                        }
                    }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                            val steppedVal = (minValue + (frac * (maxValue - minValue)).roundToInt()).coerceIn(minValue, maxValue)
                            currentOnValueChange(steppedVal)
                        }
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                val trackWidth = maxWidth
                val thumbPos = trackWidth * fraction

                // Inactive track
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                )

                // Active track fill
                Box(
                    modifier = Modifier
                        .width(thumbPos)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFF38BDF8))
                )

                // Thumb handle
                Box(
                    modifier = Modifier
                        .offset(x = (thumbPos - 9.dp).coerceAtLeast(0.dp))
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(2.dp, Color(0xFF0284C7), CircleShape)
                )
            }

            // [ - ] Stepper Button
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                    .clickable {
                        val nextVal = (currentValue - 1).coerceIn(minValue, maxValue)
                        currentOnValueChange(nextVal)
                    },
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    text = "−",
                    style = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                )
            }

            // [ + ] Stepper Button
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                    .clickable {
                        val nextVal = (currentValue + 1).coerceIn(minValue, maxValue)
                        currentOnValueChange(nextVal)
                    },
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    text = "+",
                    style = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

/**
 * Tactical M3 Expressive Slider Row with live value badge pill.
 */
@Composable
private fun ExpressiveSliderRow(
    label: String,
    valueText: String,
    fraction: Float,
    onFractionChange: (Float) -> Unit
) {
    val currentOnFractionChange by rememberUpdatedState(onFractionChange)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                text = label,
                style = TextStyle(
                    color = Color(0xFFE2E8F0),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium
                )
            )

            // Value badge pill
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                BasicText(
                    text = valueText,
                    style = TextStyle(
                        color = Color(0xFF38BDF8),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Custom tactile slider track
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val newFrac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        currentOnFractionChange(newFrac)
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val newFrac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        currentOnFractionChange(newFrac)
                    }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            val trackWidth = maxWidth
            val thumbPos = trackWidth * fraction.coerceIn(0f, 1f)

            // Inactive track
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.White.copy(alpha = 0.12f))
            )

            // Active track fill
            Box(
                modifier = Modifier
                    .width(thumbPos)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF38BDF8))
            )

            // Thumb handle
            Box(
                modifier = Modifier
                    .offset(x = (thumbPos - 9.dp).coerceAtLeast(0.dp))
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(2.dp, Color(0xFF0284C7), CircleShape)
            )
        }
    }
}
