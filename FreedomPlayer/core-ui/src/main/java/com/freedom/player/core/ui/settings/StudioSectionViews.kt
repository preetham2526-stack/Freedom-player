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
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.freedom.player.core.ui.components.touchTarget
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import kotlinx.coroutines.delay
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import com.freedom.player.core.data.*


/**
 * Unified Section Bar (Option B):
 * Merges the section dropdown selector with vertical 2dp nudge buttons (▲ / ▼) and baseline reset (↺).
 */
@Composable
internal fun StudioUnifiedSectionBar(
    activeZoneId: String,
    config: StudioLayoutConfig,
    onOpenDropdown: () -> Unit,
    onAddSection: () -> Unit = {},
    onNudgeUp: () -> Unit,
    onNudgeDown: () -> Unit,
    onResetPosition: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val tokenCount = config.getTokensForZone(activeZoneId).size

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(StudioDesignTokens.Surface1)
            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(20.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left side: Section Dropdown trigger
            Row(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clip(RoundedCornerShape(50))
                    .background(StudioDesignTokens.Surface3)
                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(50))
                    .clickable { onOpenDropdown() }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val sectionTitle = config.sections.find { it.id == activeZoneId }?.title ?: StudioZoneId.displayName(activeZoneId)
                BasicText(
                    sectionTitle,
                    style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(StudioDesignTokens.AccentPrimary.copy(alpha = 0.16f))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    BasicText(
                        "$tokenCount",
                        maxLines = 1,
                        style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    )
                }
                BasicText(
                    "▾",
                    maxLines = 1,
                    style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 12.sp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Prominent [+ New Section] M3E pill so anyone can discover section creation
            Box(
                modifier = Modifier
                    .height(34.dp)
                    .touchTarget(minHeight = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .background(StudioDesignTokens.AccentPrimary.copy(alpha = 0.16f))
                    .border(1.dp, StudioDesignTokens.AccentPrimary.copy(alpha = 0.40f), RoundedCornerShape(50))
                    .clickable { onAddSection() }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    text = "+ Section",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        color = StudioDesignTokens.AccentPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }

        // Second row: Clear Vertical Position Nudge Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                text = "Section Vertical Position",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp),
                style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Nudge Up
                Box(
                    modifier = Modifier
                        .height(30.dp)
                        .touchTarget(minHeight = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(StudioDesignTokens.Surface3)
                        .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(50))
                        .clickable {
                            onNudgeUp()
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText("▲ Up", maxLines = 1, style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold))
                }

                // Nudge Down
                Box(
                    modifier = Modifier
                        .height(30.dp)
                        .touchTarget(minHeight = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(StudioDesignTokens.Surface3)
                        .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(50))
                        .clickable {
                            onNudgeDown()
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText("▼ Down", maxLines = 1, style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold))
                }

                // Reset baseline
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .touchTarget()
                        .clip(CircleShape)
                        .background(StudioDesignTokens.Surface3)
                        .border(1.dp, StudioDesignTokens.Hairline, CircleShape)
                        .clickable {
                            onResetPosition()
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText("↺", maxLines = 1, style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}


/**
 * Section Selector Dialog listing all core spatial zones plus modular custom sections (Specification 1).
 */
@Composable
internal fun StudioSectionSelectorDialog(
    currentZoneId: String,
    config: StudioLayoutConfig,
    onSelectZone: (String) -> Unit,
    onOpenNewSection: () -> Unit,
    onDeleteSection: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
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
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(Color(0xFF14171A))
                    .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.BorderHairline, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .clickable(enabled = false) {}
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Drag Handle
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 2.dp, bottom = 4.dp)
                        .size(width = 36.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.20f))
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicText(
                        "PLAYER SECTIONS",
                        style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    )
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .touchTarget()
                            .clip(CircleShape)
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.Hairline, CircleShape)
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText("✕", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                    }
                }

                // Scrollable List of All Sections
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (config.sections.isNotEmpty()) {
                        BasicText(
                            "ACTIVE SECTIONS (${config.sections.size})",
                            style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        )

                        config.sections.forEach { section ->
                            val isSelected = section.id == currentZoneId
                            val count = section.tokens.size

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.14f) else StudioDesignTokens.Surface2)
                                    .border(
                                        1.dp,
                                        if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { onSelectZone(section.id) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f, fill = false),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        BasicText(
                                            section.title,
                                            style = TextStyle(
                                                color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkPrimary,
                                                fontSize = 13.5.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        BasicText(
                                            if (section.orientation == "vertical") "· Vertical" else "· Row (${(section.yPercent * 100).toInt()}%)",
                                            style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp),
                                            maxLines = 1
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Surface3)
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            BasicText(
                                                "$count items",
                                                style = TextStyle(
                                                    color = if (isSelected) Color.Black else StudioDesignTokens.InkSecondary,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                        }

                                        // Delete Section button
                                        Box(
                                            modifier = Modifier
                                                .touchTarget()
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(StudioDesignTokens.AccentDanger.copy(alpha = 0.16f))
                                                .clickable {
                                                    onDeleteSection(section.id)
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            BasicText("✕", style = TextStyle(color = StudioDesignTokens.AccentDanger, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                "No sections active. Tap below to create your first section.",
                                style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 12.sp)
                            )
                        }
                    }
                }

                // [+ Add Section] button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(StudioDesignTokens.AccentPrimary.copy(alpha = 0.15f))
                        .border(1.dp, StudioDesignTokens.AccentPrimary, RoundedCornerShape(10.dp))
                        .clickable { onOpenNewSection() }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText("+ Add Section", style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

@Composable
internal fun StudioNewSectionModal(
    onDismiss: () -> Unit,
    onAddSection: (title: String, orientation: String, yPercent: Float, boundsMode: String, itemSpacingDp: Float, xPercent: Float) -> Unit
) {
    var sectionTitle by remember { mutableStateOf("") }
    var orientation by remember { mutableStateOf("horizontal") }
    var yPercent by remember { mutableStateOf(0.50f) }
    var boundsMode by remember { mutableStateOf(com.freedom.player.core.data.StudioBoundsMode.SAFE_INSETS) }
    var itemSpacingDp by remember { mutableStateOf(8f) }
    var xPercent by remember { mutableStateOf(0.50f) }
    val haptic = LocalHapticFeedback.current
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(200)
        try {
            focusRequester.requestFocus()
        } catch (e: IllegalStateException) {
            // Node not yet attached to composition hierarchy
        }
    }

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
                    .clip(RoundedCornerShape(28.dp))
                    .background(StudioDesignTokens.Surface2)
                    .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.BorderHairline, RoundedCornerShape(28.dp))
                    .clickable(enabled = false) {}
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicText(
                        "NEW CUSTOM SECTION",
                        style = TextStyle(color = StudioDesignTokens.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    )
                    Box(
                        modifier = Modifier
                            .touchTarget()
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(StudioDesignTokens.Surface3)
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText("✕", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                    }
                }

                BasicText(
                    "Create a custom section placed anywhere on the player canvas to house tools, actions, or markers.",
                    style = TextStyle(color = StudioDesignTokens.TextSecondary, fontSize = 11.5.sp)
                )

                // Section Title Input
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    BasicText("SECTION TITLE", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .touchTarget(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(10.dp))
                            .clickable {
                                try { focusRequester.requestFocus() } catch (e: IllegalStateException) {}
                            }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (sectionTitle.isEmpty()) {
                            BasicText("e.g. Quick Actions, Floating Tools", style = TextStyle(color = StudioDesignTokens.InkSubtle, fontSize = 13.sp))
                        }
                        androidx.compose.foundation.text.BasicTextField(
                            value = sectionTitle,
                            onValueChange = { sectionTitle = it },
                            textStyle = TextStyle(color = StudioDesignTokens.TextPrimary, fontSize = 13.sp),
                            cursorBrush = androidx.compose.ui.graphics.SolidColor(StudioDesignTokens.AccentPrimary),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                        )
                    }
                }

                // Orientation Selector
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    BasicText("ORIENTATION", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("horizontal" to "Horizontal Row", "vertical" to "Vertical Column").forEach { (mode, label) ->
                            val isSelected = orientation == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.16f) else StudioDesignTokens.Surface2)
                                    .border(
                                        1.dp,
                                        if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        orientation = mode
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(
                                    label,
                                    style = TextStyle(
                                        color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.TextSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                )
                            }
                        }
                    }
                }

                // Bounds Mode Selector (Safe Insets vs Edge-to-Edge)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    BasicText("BOUNDS MODE", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            com.freedom.player.core.data.StudioBoundsMode.SAFE_INSETS to "Safe Insets",
                            com.freedom.player.core.data.StudioBoundsMode.EDGE_TO_EDGE to "Edge-to-Edge"
                        ).forEach { (mode, label) ->
                            val isSelected = boundsMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.16f) else StudioDesignTokens.Surface2)
                                    .border(
                                        1.dp,
                                        if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        boundsMode = mode
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(
                                    label,
                                    style = TextStyle(
                                        color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.TextSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Icon / Item Spacing Stepper
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicText("ICON SPACING", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .touchTarget()
                                .clip(CircleShape)
                                .background(StudioDesignTokens.Surface3)
                                .clickable { itemSpacingDp = (itemSpacingDp - 2f).coerceIn(0f, 32f) },
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText("−", style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                        }
                        BasicText(
                            "${itemSpacingDp.toInt()} dp",
                            style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        )
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .touchTarget()
                                .clip(CircleShape)
                                .background(StudioDesignTokens.Surface3)
                                .clickable { itemSpacingDp = (itemSpacingDp + 2f).coerceIn(0f, 32f) },
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText("+", style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                        }
                    }
                }

                // Horizontal Anchor (for Vertical Column)
                if (orientation == "vertical") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        BasicText("HORIZONTAL ANCHOR", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(0.05f to "Left", 0.50f to "Center", 0.95f to "Right").forEach { (xp, label) ->
                                val isSelected = kotlin.math.abs(xPercent - xp) < 0.1f
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.16f) else StudioDesignTokens.Surface2)
                                        .border(
                                            1.dp,
                                            if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable {
                                            xPercent = xp
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        label,
                                        style = TextStyle(
                                            color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.TextSecondary,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Vertical Initial Position Slider
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicText("INITIAL VERTICAL POSITION", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold))
                        BasicText("${(yPercent * 100f).toInt()}%", style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .touchTarget()
                                .clip(CircleShape)
                                .background(StudioDesignTokens.Surface3)
                                .clickable { yPercent = (yPercent - 0.05f).coerceIn(0f, 1f) },
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText("▲", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 10.sp))
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(StudioDesignTokens.Surface4)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(yPercent.coerceIn(0.02f, 1f))
                                    .fillMaxHeight()
                                    .background(StudioDesignTokens.AccentPrimary, RoundedCornerShape(4.dp))
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .touchTarget()
                                .clip(CircleShape)
                                .background(StudioDesignTokens.Surface3)
                                .clickable { yPercent = (yPercent + 0.05f).coerceIn(0f, 1f) },
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText("▼", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 10.sp))
                        }
                    }
                }

                // Action Buttons
                val effectiveTitle = if (sectionTitle.isNotBlank()) sectionTitle.trim() else "Custom Section"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(StudioDesignTokens.Surface3)
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText("Cancel", maxLines = 1, style = TextStyle(color = StudioDesignTokens.TextSecondary, fontSize = 13.sp))
                    }

                    Box(
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(StudioDesignTokens.AccentPrimary)
                            .clickable {
                                onAddSection(effectiveTitle, orientation, yPercent, boundsMode, itemSpacingDp, if (orientation == "vertical") xPercent else 0.50f)
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            "Create Section",
                            maxLines = 1,
                            style = TextStyle(
                                color = StudioDesignTokens.OnAccentPrimary,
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

