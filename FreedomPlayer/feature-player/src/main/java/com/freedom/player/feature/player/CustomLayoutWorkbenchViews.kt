package com.freedom.player.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import com.freedom.player.core.ui.components.touchTarget
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import com.freedom.player.core.data.*
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.*


/**
 * Bottom control bar shown while in Global Edit Mode.
 * Docked at the bottom so the physical top and header bar remain 100% visible and unblocked.
 */
@Composable
internal fun InSituEditBottomBar(
    onApplyTemplate: (String) -> Unit,
    onReset: () -> Unit,
    onDone: () -> Unit,
    onCancel: () -> Unit
) {
    val colors = LocalFreedomColors.current

    Row(
        modifier = Modifier
            .wrapContentWidth()
            .background(Color.Black.copy(alpha = 0.88f), RoundedCornerShape(10.dp))
            .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.4f), RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicText(
            "Mode 5: Custom",
            style = TextStyle(color = Color(0xFF38BDF8), fontSize = 12.sp, fontWeight = FontWeight.Bold)
        )

        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText("Templates:", style = TextStyle(color = Color.White.copy(alpha = 0.5f), fontSize = 10.sp))

            listOf(
                "center" to "Center",
                "bottom" to "Bottom",
                "minimalist" to "Minimal",
                "one_handed" to "1-Hand"
            ).forEach { (tKey, tLabel) ->
                Box(
                    modifier = Modifier
                        .background(Color.White.copy(alpha = 0.10f), RoundedCornerShape(5.dp))
                        .clickable { onApplyTemplate(tKey) }
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    BasicText(tLabel, style = TextStyle(color = Color.White, fontSize = 10.sp))
                }
            }
        }

        Box(
            modifier = Modifier
                .background(Color.White.copy(alpha = 0.10f), RoundedCornerShape(5.dp))
                .clickable { onReset() }
                .padding(horizontal = 7.dp, vertical = 3.dp)
        ) {
            BasicText("Reset All", style = TextStyle(color = Color(0xFFFBBF24), fontSize = 10.sp, fontWeight = FontWeight.Medium))
        }

        Box(
            modifier = Modifier
                .background(Color.White.copy(alpha = 0.10f), RoundedCornerShape(5.dp))
                .clickable { onCancel() }
                .padding(horizontal = 7.dp, vertical = 3.dp)
        ) {
            BasicText("Cancel", style = TextStyle(color = Color.White.copy(alpha = 0.85f), fontSize = 10.sp))
        }

        Box(
            modifier = Modifier
                .background(colors.playerAccent, RoundedCornerShape(5.dp))
                .clickable { onDone() }
                .padding(horizontal = 10.dp, vertical = 3.dp)
        ) {
            BasicText("Save", style = TextStyle(color = Color.Black, fontSize = 10.5.sp, fontWeight = FontWeight.Bold))
        }
    }
}


/**
 * Option B: Magnified Center Workbench.
 * Provides a comfortable, enlarged stage in the center of the screen to edit the selected zone in isolation.
 */
@Composable
internal fun MagnifiedCenterWorkbench(
    activeZone: String,
    workingLayout: CustomGridLayout,
    state: PlayerState,
    isGlass: Boolean,
    onBack: () -> Unit,
    onRotate: () -> Unit,
    onUpdateLayout: (CustomGridLayout) -> Unit,
    onClose: () -> Unit,
    onResetZoneToDefault: () -> Unit
) {
    val colors = LocalFreedomColors.current
    val zoneTokens = getZoneTokens(workingLayout, activeZone)
    var activeSizeMenuIndex by remember { mutableStateOf(-1) }
    var activeHeightMenuIndex by remember { mutableStateOf(-1) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.70f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { /* consume background touches */ },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .wrapContentHeight()
                .background(Color(0xFF131722).copy(alpha = 0.96f), RoundedCornerShape(16.dp))
                .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .background(colors.playerAccent.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                            .border(0.75.dp, colors.playerAccent, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        BasicText(
                            "WORKBENCH: ${zoneDisplayName(activeZone).uppercase()}",
                            style = TextStyle(color = colors.playerAccent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                    BasicText(
                        "Tap item for ✕ delete • Long-press to resize • Drag spacer to adjust width",
                        style = TextStyle(color = Color.White.copy(alpha = 0.60f), fontSize = 10.sp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Reset Zone
                    Box(
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.10f), RoundedCornerShape(6.dp))
                            .clickable { onResetZoneToDefault() }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        BasicText("↺ Reset Zone", style = TextStyle(color = Color(0xFFFBBF24), fontSize = 11.sp, fontWeight = FontWeight.Medium))
                    }

                    // Done
                    Box(
                        modifier = Modifier
                            .background(colors.playerAccent, RoundedCornerShape(6.dp))
                            .clickable { onClose() }
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        BasicText("✕ Done", style = TextStyle(color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                    }
                }
            }

            // STAGE TRACK (Enlarged token sequence)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    .border(0.75.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 12.dp)
            ) {
                if (zoneTokens.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            "This zone is empty. Tap any button or structure token below to add it.",
                            style = TextStyle(color = Color.White.copy(alpha = 0.45f), fontSize = 11.5.sp)
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        zoneTokens.forEachIndexed { idx, token ->
                            WorkbenchTokenCard(
                                token = token,
                                index = idx,
                                totalCount = zoneTokens.size,
                                isSelected = state.selectedEditTokenIndex == idx,
                                isIndestructible = token.id == LayoutTokenId.OVERFLOW_MENU,
                                isGlass = isGlass,
                                state = state,
                                onBack = onBack,
                                onRotate = onRotate,
                                onSelect = {
                                    state.selectedEditTokenIndex = if (state.selectedEditTokenIndex == idx) -1 else idx
                                },
                                onDelete = {
                                    val updated = removeTokenFromZone(workingLayout, activeZone, idx)
                                    onUpdateLayout(updated)
                                    state.selectedEditTokenIndex = -1
                                },
                                onMoveEarlier = {
                                    if (idx > 0) {
                                        val updated = swapTokensInZone(workingLayout, activeZone, idx, idx - 1)
                                        onUpdateLayout(updated)
                                        state.selectedEditTokenIndex = idx - 1
                                    }
                                },
                                onMoveLater = {
                                    if (idx < zoneTokens.size - 1) {
                                        val updated = swapTokensInZone(workingLayout, activeZone, idx, idx + 1)
                                        onUpdateLayout(updated)
                                        state.selectedEditTokenIndex = idx + 1
                                    }
                                },
                                onSpacerWidthChange = { delta ->
                                    val updated = updateTokenInZone(workingLayout, activeZone, idx) {
                                        val newW = (it.value + delta).coerceIn(4f, 80f)
                                        it.copy(value = newW)
                                    }
                                    onUpdateLayout(updated)
                                },
                                onSizeChange = { newSize ->
                                    val updated = updateTokenInZone(workingLayout, activeZone, idx) {
                                        it.copy(size = newSize)
                                    }
                                    onUpdateLayout(updated)
                                },
                                onShowSizeMenu = {
                                    activeSizeMenuIndex = idx
                                },
                                onShowHeightMenu = {
                                    activeHeightMenuIndex = idx
                                }
                            )
                        }
                    }
                }
            }

            // Size Picker Popup
            if (activeSizeMenuIndex in zoneTokens.indices) {
                val targetToken = zoneTokens[activeSizeMenuIndex]
                Popup(
                    alignment = Alignment.Center,
                    onDismissRequest = { activeSizeMenuIndex = -1 }
                ) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFF1E2430), RoundedCornerShape(10.dp))
                            .border(1.dp, colors.playerAccent, RoundedCornerShape(10.dp))
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            BasicText("SELECT BUTTON SIZE", style = TextStyle(color = colors.playerAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(TokenSize.S to "S (32dp)", TokenSize.M to "M (42dp)", TokenSize.L to "L (56dp)", TokenSize.XL to "XL (72dp)").forEach { (sz, lbl) ->
                                    Box(
                                        modifier = Modifier
                                            .background(if (targetToken.size == sz) colors.playerAccent else Color.White.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
                                            .clickable {
                                                val updated = updateTokenInZone(workingLayout, activeZone, activeSizeMenuIndex) {
                                                    it.copy(size = sz)
                                                }
                                                onUpdateLayout(updated)
                                                activeSizeMenuIndex = -1
                                            }
                                            .padding(horizontal = 8.dp, vertical = 5.dp)
                                    ) {
                                        BasicText(lbl, style = TextStyle(color = if (targetToken.size == sz) Color.Black else Color.White, fontSize = 10.sp, fontWeight = FontWeight.Medium))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Separator Height Picker Popup
            if (activeHeightMenuIndex in zoneTokens.indices) {
                val targetToken = zoneTokens[activeHeightMenuIndex]
                Popup(
                    alignment = Alignment.Center,
                    onDismissRequest = { activeHeightMenuIndex = -1 }
                ) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFF1E2430), RoundedCornerShape(10.dp))
                            .border(1.dp, colors.playerAccent, RoundedCornerShape(10.dp))
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            BasicText("SEPARATOR HEIGHT", style = TextStyle(color = colors.playerAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(TokenSize.S to "Short (16dp)", TokenSize.M to "Medium (24dp)", TokenSize.L to "Tall (32dp)").forEach { (sz, lbl) ->
                                    Box(
                                        modifier = Modifier
                                            .background(if (targetToken.size == sz) colors.playerAccent else Color.White.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
                                            .clickable {
                                                val updated = updateTokenInZone(workingLayout, activeZone, activeHeightMenuIndex) {
                                                    it.copy(size = sz)
                                                }
                                                onUpdateLayout(updated)
                                                activeHeightMenuIndex = -1
                                            }
                                            .padding(horizontal = 8.dp, vertical = 5.dp)
                                    ) {
                                        BasicText(lbl, style = TextStyle(color = if (targetToken.size == sz) Color.Black else Color.White, fontSize = 10.sp, fontWeight = FontWeight.Medium))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ACTION LIBRARY DOCK (Direct Add / Option C)
            WorkbenchActionLibraryDock(
                onAddToken = { newToken ->
                    val updated = addTokenToZone(workingLayout, activeZone, newToken).withEnforcedIndestructibleTokens()
                    onUpdateLayout(updated)
                    state.selectedEditTokenIndex = getZoneTokens(updated, activeZone).size - 1
                }
            )
        }
    }
}


@Composable
internal fun WorkbenchTokenCard(
    token: CustomLayoutToken,
    index: Int,
    totalCount: Int,
    isSelected: Boolean,
    isIndestructible: Boolean,
    isGlass: Boolean,
    state: PlayerState,
    onBack: () -> Unit,
    onRotate: () -> Unit,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
    onMoveEarlier: () -> Unit,
    onMoveLater: () -> Unit,
    onSpacerWidthChange: (Float) -> Unit,
    @Suppress("UNUSED_PARAMETER") onSizeChange: (String) -> Unit,
    onShowSizeMenu: () -> Unit,
    onShowHeightMenu: () -> Unit
) {
    val colors = LocalFreedomColors.current

    Box(
        modifier = Modifier
            .wrapContentSize()
            .padding(top = 8.dp, end = 8.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Main Token Representation Box
            Box(
                modifier = Modifier
                    .then(
                        if (isSelected) Modifier.border(1.5.dp, colors.playerAccent, RoundedCornerShape(8.dp))
                        else Modifier.border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(8.dp))
                    )
                    .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(8.dp))
                    .padding(6.dp)
                    .pointerInput(token) {
                        detectTapGestures(
                            onTap = { onSelect() },
                            onLongPress = {
                                if (token.type == LayoutTokenType.ACTION) onShowSizeMenu()
                                else if (token.type == LayoutTokenType.SEPARATOR || token.type == LayoutTokenType.DIVIDER) onShowHeightMenu()
                            }
                        )
                    }
            ) {
                when (token.type) {
                    LayoutTokenType.SPACER -> {
                        if (token.spacerMode == SpacerMode.ELASTIC_TITLE_COMPRESS || token.spacerMode == SpacerMode.ELASTIC) {
                            Box(
                                modifier = Modifier
                                    .height(36.dp)
                                    .background(Color(0xFF8B5CF6).copy(alpha = 0.20f), RoundedCornerShape(6.dp))
                                    .border(1.dp, Color(0xFF8B5CF6), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText("⇥ Elastic Spacer ⇤", style = TextStyle(color = Color(0xFFA78BFA), fontSize = 10.sp, fontWeight = FontWeight.SemiBold))
                            }
                        } else {
                            // Fixed Spacer: Direct Finger Drag to Resize!
                            Box(
                                modifier = Modifier
                                    .height(36.dp)
                                    .background(Color(0xFF38BDF8).copy(alpha = 0.20f), RoundedCornerShape(6.dp))
                                    .border(1.dp, Color(0xFF38BDF8), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp)
                                    .pointerInput(token.value) {
                                        detectHorizontalDragGestures { change, dragAmount ->
                                            change.consume()
                                            onSpacerWidthChange(dragAmount * 0.4f)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(
                                    "◀ ↔ ${token.value.toInt()}dp ▶",
                                    style = TextStyle(color = Color(0xFF38BDF8), fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                    LayoutTokenType.STOPPER -> {
                        Box(
                            modifier = Modifier
                                .height(36.dp)
                                .background(Color(0xFFEC4899).copy(alpha = 0.20f), RoundedCornerShape(6.dp))
                                .border(1.dp, Color(0xFFEC4899), RoundedCornerShape(6.dp))
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText("❚ STOPPER ❚", style = TextStyle(color = Color(0xFFF472B6), fontSize = 10.5.sp, fontWeight = FontWeight.Bold))
                        }
                    }
                    LayoutTokenType.DIVIDER, LayoutTokenType.SEPARATOR -> {
                        val dividerH = when (token.size) {
                            TokenSize.S -> 16.dp
                            TokenSize.L -> 32.dp
                            else -> 24.dp
                        }
                        Box(
                            modifier = Modifier
                                .height(36.dp)
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .height(dividerH)
                                        .background(Color.White)
                                )
                                BasicText("| Separator", style = TextStyle(color = Color.White.copy(alpha = 0.8f), fontSize = 9.sp))
                            }
                        }
                    }
                    LayoutTokenType.FURNITURE -> {
                        Box(
                            modifier = Modifier
                                .height(36.dp)
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                when (token.id) {
                                    LayoutTokenId.VIDEO_TITLE -> "Video Title"
                                    LayoutTokenId.SEEK_BAR -> "══ SeekBar ══"
                                    LayoutTokenId.TIME_ELAPSED -> "00:00 (Elapsed)"
                                    LayoutTokenId.TIME_DURATION -> "00:00 (Duration)"
                                    LayoutTokenId.TIME_COMBINED -> "00:00 / 00:00"
                                    else -> token.id
                                },
                                style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            )
                        }
                    }
                    else -> {
                        // Action Token
                        RenderActionToken(
                            token = token,
                            state = state,
                            isGlass = isGlass,
                            onBack = onBack,
                            onRotate = onRotate,
                            isEditMode = true,
                            onClick = onSelect
                        )
                    }
                }
            }

            // Quick Reorder Nudge Handles below the token: [ ◀ ] [ ▶ ]
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (index > 0) {
                    Box(
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(4.dp))
                            .clickable { onMoveEarlier() }
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        BasicText("◀", style = TextStyle(color = Color.White, fontSize = 9.sp))
                    }
                }
                if (index < totalCount - 1) {
                    Box(
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(4.dp))
                            .clickable { onMoveLater() }
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        BasicText("▶", style = TextStyle(color = Color.White, fontSize = 9.sp))
                    }
                }
            }
        }

        // RED ✕ BADGE on Top-Right Corner when Selected
        if (isSelected && !isIndestructible) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .touchTarget()
                    .clickable { onDelete() },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(FreedomPalette.DangerRed),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText("✕", style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}


@Composable
internal fun WorkbenchActionLibraryDock(
    onAddToken: (CustomLayoutToken) -> Unit
) {
    val colors = LocalFreedomColors.current
    var selectedCategory by remember { mutableStateOf("structure") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .border(0.75.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(10.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Category Tabs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "structure" to "Layout & Structure",
                    "transport" to "Playback Transport",
                    "tools" to "Tools & Actions"
                ).forEach { (catKey, catLabel) ->
                    val isCatActive = selectedCategory == catKey
                    Box(
                        modifier = Modifier
                            .background(if (isCatActive) colors.playerAccent.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.06f), RoundedCornerShape(6.dp))
                            .border(0.75.dp, if (isCatActive) colors.playerAccent else Color.Transparent, RoundedCornerShape(6.dp))
                            .clickable { selectedCategory = catKey }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        BasicText(
                            catLabel,
                            style = TextStyle(
                                color = if (isCatActive) colors.playerAccent else Color.White.copy(alpha = 0.70f),
                                fontSize = 10.5.sp,
                                fontWeight = if (isCatActive) FontWeight.Bold else FontWeight.Normal
                            )
                        )
                    }
                }
            }

            BasicText("Tap item to add to zone", style = TextStyle(color = Color.White.copy(alpha = 0.45f), fontSize = 9.5.sp))
        }

        // Horizontal items row in selected category
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (selectedCategory) {
                "structure" -> {
                    // | Separator
                    ActionLibraryItemPill("| Separator", "Visual divider line") {
                        onAddToken(CustomLayoutToken(type = LayoutTokenType.SEPARATOR, size = TokenSize.M))
                    }
                    // Fixed Spacer
                    ActionLibraryItemPill("Fixed Spacer", "Touch-resizable gap") {
                        onAddToken(CustomLayoutToken(type = LayoutTokenType.SPACER, spacerMode = SpacerMode.FIXED_DP, value = 16f))
                    }
                    // Elastic Spacer
                    ActionLibraryItemPill("Elastic Spacer", "Dynamic expanding/squeezing gap") {
                        onAddToken(CustomLayoutToken(type = LayoutTokenType.SPACER, spacerMode = SpacerMode.ELASTIC, value = 0f))
                    }
                    // Stopper
                    ActionLibraryItemPill("❚ Stopper ❚", "Containment boundary wall") {
                        onAddToken(CustomLayoutToken(type = LayoutTokenType.STOPPER))
                    }
                }
                "transport" -> {
                    ActionLibraryItemPill("⏮ Prev", "Previous video") { onAddToken(CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.PREV)) }
                    ActionLibraryItemPill("⏯ Play/Pause", "Toggle playback") { onAddToken(CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.PLAY_PAUSE, size = TokenSize.L)) }
                    ActionLibraryItemPill("⏭ Next", "Next video") { onAddToken(CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.NEXT)) }
                    ActionLibraryItemPill("⏪ -10s", "Rewind 10s") { onAddToken(CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.SEEK_BACKWARD_10)) }
                    ActionLibraryItemPill("⏩ +10s", "Forward 10s") { onAddToken(CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.SEEK_FORWARD_10)) }
                    ActionLibraryItemPill("🎧 Audio Track", "Switch audio stream") { onAddToken(CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.AUDIO_TRACK)) }
                    ActionLibraryItemPill("📷 Screenshot", "Capture current frame") { onAddToken(CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.SCREENSHOT)) }
                }
                "tools" -> {
                    ActionLibraryItemPill("← Back", "Exit player") { onAddToken(CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.BACK)) }
                    ActionLibraryItemPill("🔒 Lock", "Lock controls") { onAddToken(CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.LOCK)) }
                    ActionLibraryItemPill("⛶ Aspect", "Scale mode") { onAddToken(CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.ASPECT_RATIO)) }
                    ActionLibraryItemPill("📺 Cast", "Wireless display") { onAddToken(CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.CAST)) }
                    ActionLibraryItemPill("HW Decoder", "Hardware decoding") { onAddToken(CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.HW_DECODER)) }
                    ActionLibraryItemPill("CC Subtitles", "Toggle subtitles") { onAddToken(CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.SUBTITLES)) }
                    ActionLibraryItemPill("🔖 Bookmark", "Add bookmark") { onAddToken(CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.BOOKMARK)) }
                    ActionLibraryItemPill("📃 Playlist", "Playlist & folder panel") { onAddToken(CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.PLAYLIST)) }
                    ActionLibraryItemPill("🔄 Rotate", "Orientation toggle") { onAddToken(CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.ROTATE, size = TokenSize.S)) }
                    ActionLibraryItemPill("🔁 Loop", "Repeat mode") { onAddToken(CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.LOOP, size = TokenSize.S)) }
                    ActionLibraryItemPill("⚡ Speed", "Playback rate") { onAddToken(CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.SPEED, size = TokenSize.S)) }
                    ActionLibraryItemPill("🔇 Mute", "Toggle audio") { onAddToken(CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.MUTE, size = TokenSize.S)) }
                    ActionLibraryItemPill("🎚 EQ", "Equalizer") { onAddToken(CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.EQUALIZER, size = TokenSize.S)) }
                    ActionLibraryItemPill("🗔 PiP", "Picture in picture") { onAddToken(CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.PIP, size = TokenSize.S)) }
                    ActionLibraryItemPill("🎧 Bg Play", "Play in background") { onAddToken(CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.BACKGROUND_PLAY, size = TokenSize.S)) }
                    ActionLibraryItemPill("⋮ Menu", "Options menu") { onAddToken(CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.OVERFLOW_MENU)) }
                }
            }
        }
    }
}


@Composable
internal fun ActionLibraryItemPill(
    label: String,
    hint: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
            .border(0.75.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            BasicText(label, style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold))
            BasicText(hint, style = TextStyle(color = Color.White.copy(alpha = 0.50f), fontSize = 8.5.sp))
        }
    }
}
