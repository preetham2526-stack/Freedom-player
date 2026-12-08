package com.freedom.player.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.freedom.player.core.ui.LocalFreedomColors
import kotlin.math.roundToInt

/**
 * Unified Landscape Circular Seekbar Pin Configuration Dialog.
 * Supports Pin Style, Color (Auto / Track / White / Accent / Custom Wheel),
 * Resting Size (Auto or 0..14dp), and Excited/Drag Size (Auto or 4..20dp)
 * with an interactive Rest vs. Excited live preview.
 */
@Composable
fun SeekbarPinDialog(
    initialPinStyle: String,
    initialPinSize: String,
    initialPinExcitedSize: String,
    initialPinColor: String,
    seekbarStyle: String = "youtube",
    seekbarThickness: String = "medium",
    trackAccentColor: Color,
    themeAccentColor: Color = trackAccentColor,
    onApply: (pinStyle: String, pinSize: String, pinExcitedSize: String, pinColor: String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalFreedomColors.current

    var pinStyle by remember { mutableStateOf(normalizeSeekbarPinStyle(initialPinStyle)) }
    var pinSizeMode by remember {
        mutableStateOf(
            parseSeekbarPinRadiusDp(
                initialPinSize,
                SeekbarPinDefaults.MIN_REST_RADIUS_DP,
                SeekbarPinDefaults.MAX_REST_RADIUS_DP
            )?.let(::formatSeekbarPinRadiusValue) ?: SeekbarPinDefaults.PIN_SIZE_AUTO
        )
    }
    var pinExcitedSizeMode by remember {
        mutableStateOf(
            parseSeekbarPinRadiusDp(
                initialPinExcitedSize,
                SeekbarPinDefaults.MIN_EXCITED_RADIUS_DP,
                SeekbarPinDefaults.MAX_EXCITED_RADIUS_DP
            )?.let(::formatSeekbarPinRadiusValue) ?: SeekbarPinDefaults.PIN_EXCITED_SIZE_AUTO
        )
    }
    var pinColorMode by remember {
        mutableStateOf(initialPinColor.trim().ifBlank { SeekbarPinDefaults.PIN_COLOR_AUTO })
    }

    var previewExcited by remember { mutableStateOf(false) }
    var previewProgress by remember { mutableFloatStateOf(0.45f) }
    var showColorPicker by remember { mutableStateOf(false) }

    val customHexColor = remember(pinColorMode) {
        if (pinColorMode.startsWith("#")) parseHexColorOrNull(pinColorMode) else null
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 650.dp)
                .wrapContentHeight()
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surfaceContainerHigh)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(28.dp))
                .padding(20.dp)
        ) {
            // Sticky Header: Title + Reset [ ↺ ]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f, fill = false).padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    BasicText(
                        text = "Seekbar Pin",
                        style = TextStyle(color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    BasicText(
                        text = "Circular dot style, size, excited bloom & color",
                        style = TextStyle(color = colors.onSurfaceVariant, fontSize = 12.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colors.text.copy(alpha = 0.08f))
                        .clickable {
                            pinStyle = SeekbarPinDefaults.PIN_STYLE_AUTO
                            pinSizeMode = SeekbarPinDefaults.PIN_SIZE_AUTO
                            pinExcitedSizeMode = SeekbarPinDefaults.PIN_EXCITED_SIZE_AUTO
                            pinColorMode = SeekbarPinDefaults.PIN_COLOR_AUTO
                        },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "↺",
                        style = TextStyle(color = colors.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live Interactive Preview Box with Rest / Excited Toggle
                val onAccentColor = if (colors.accent.luminance() > 0.55f) Color(0xFF0F172A) else Color.White
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceContainer)
                        .border(1.dp, colors.outlineVariant, RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicText(
                            text = "LIVE PREVIEW",
                            style = TextStyle(color = colors.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(colors.text.copy(alpha = 0.07f))
                                .padding(2.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            listOf(false to "Rest", true to "Excited").forEach { (excitedState, label) ->
                                val selected = previewExcited == excitedState
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(if (selected) colors.accent else Color.Transparent)
                                        .clickable { previewExcited = excitedState }
                                        .padding(horizontal = 9.dp, vertical = 3.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        text = label,
                                        style = TextStyle(
                                            color = if (selected) onAccentColor else colors.onSurfaceVariant,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    FreedomProgressBar(
                        progress = previewProgress,
                        onSeek = { previewProgress = it },
                        style = seekbarStyle,
                        thicknessMode = seekbarThickness,
                        activeColor = trackAccentColor,
                        pinStyle = pinStyle,
                        pinSizeMode = pinSizeMode,
                        pinExcitedSizeMode = pinExcitedSizeMode,
                        pinColorMode = pinColorMode,
                        themeAccentColor = themeAccentColor,
                        previewExcited = previewExcited,
                        chapterBoundaries = listOf(0.25f, 0.72f),
                        bookmarkFractions = listOf(0.38f),
                        barContainerHeight = 48.dp
                    )
                }

                // 1. Pin Style Selector (2 neat rows so labels never wrap or clip)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BasicText(
                        text = "PIN STYLE",
                        style = TextStyle(color = colors.onSurfaceVariant, fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    val styleRows = listOf(
                        listOf(
                            SeekbarPinDefaults.PIN_STYLE_AUTO to "Auto",
                            SeekbarPinDefaults.PIN_STYLE_SOLID to "Solid Dot",
                            SeekbarPinDefaults.PIN_STYLE_BORDERED to "Bordered"
                        ),
                        listOf(
                            SeekbarPinDefaults.PIN_STYLE_RING to "Hollow Ring",
                            SeekbarPinDefaults.PIN_STYLE_HALO to "Glowing Halo"
                        )
                    )
                    styleRows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowItems.forEach { (key, label) ->
                                val isSelected = pinStyle == key
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(50))
                                        .background(if (isSelected) colors.accent else colors.text.copy(alpha = 0.06f))
                                        .border(
                                            1.dp,
                                            if (isSelected) colors.accent else colors.outlineVariant,
                                            RoundedCornerShape(50)
                                        )
                                        .clickable { pinStyle = key }
                                        .padding(horizontal = 6.dp, vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        text = label,
                                        style = TextStyle(
                                            color = if (isSelected) onAccentColor else colors.text,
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
                }

                // 2. Pin Color Selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicText(
                            text = "PIN COLOR",
                            style = TextStyle(color = colors.onSurfaceVariant, fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        BasicText(
                            text = seekbarPinColorDisplayName(pinColorMode),
                            style = TextStyle(color = colors.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            SeekbarPinDefaults.PIN_COLOR_AUTO to "Auto",
                            SeekbarPinDefaults.PIN_COLOR_TRACK to "Track",
                            SeekbarPinDefaults.PIN_COLOR_WHITE to "White",
                            SeekbarPinDefaults.PIN_COLOR_ACCENT to "Accent"
                        ).forEach { (key, label) ->
                            val isSelected = pinColorMode.equals(key, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (isSelected) colors.accent else colors.text.copy(alpha = 0.06f))
                                    .border(
                                        1.dp,
                                        if (isSelected) colors.accent else colors.outlineVariant,
                                        RoundedCornerShape(50)
                                    )
                                    .clickable { pinColorMode = key }
                                    .padding(horizontal = 4.dp, vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(
                                    text = label,
                                    style = TextStyle(
                                        color = if (isSelected) onAccentColor else colors.text,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Custom Hex Wheel Button with Swatch
                        val isCustomHex = customHexColor != null
                        Row(
                            modifier = Modifier
                                .weight(1.15f)
                                .clip(RoundedCornerShape(50))
                                .background(if (isCustomHex) colors.accent.copy(alpha = 0.18f) else colors.text.copy(alpha = 0.06f))
                                .border(
                                    1.dp,
                                    if (isCustomHex) colors.accent else colors.outlineVariant,
                                    RoundedCornerShape(50)
                                )
                                .clickable { showColorPicker = true }
                                .padding(horizontal = 6.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(customHexColor ?: trackAccentColor)
                                    .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                            )
                            BasicText(
                                text = "Custom",
                                style = TextStyle(
                                    color = if (isCustomHex) colors.accent else colors.text,
                                    fontSize = 11.sp,
                                    fontWeight = if (isCustomHex) FontWeight.Bold else FontWeight.Medium
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // 3. Resting Size Slider (Auto or 0.0..14.0 dp)
                PinRadiusSliderCard(
                    title = "RESTING SIZE",
                    sizeMode = pinSizeMode,
                    minDp = SeekbarPinDefaults.MIN_REST_RADIUS_DP,
                    maxDp = SeekbarPinDefaults.MAX_REST_RADIUS_DP,
                    fallbackStartDp = 6.0f,
                    accentColor = colors.accent,
                    textColor = colors.text,
                    mutedColor = colors.onSurfaceVariant,
                    onSizeModeChange = { next ->
                        pinSizeMode = next
                        previewExcited = false
                    }
                )

                // 4. Excited (Drag) Size Slider (Auto or 4.0..20.0 dp)
                PinRadiusSliderCard(
                    title = "EXCITED SIZE (DRAG)",
                    sizeMode = pinExcitedSizeMode,
                    minDp = SeekbarPinDefaults.MIN_EXCITED_RADIUS_DP,
                    maxDp = SeekbarPinDefaults.MAX_EXCITED_RADIUS_DP,
                    fallbackStartDp = 9.0f,
                    accentColor = colors.accent,
                    textColor = colors.text,
                    mutedColor = colors.onSurfaceVariant,
                    onSizeModeChange = { next ->
                        pinExcitedSizeMode = next
                        previewExcited = true
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Actions Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colors.text.copy(alpha = 0.08f))
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "Cancel",
                        style = TextStyle(color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(colors.accent)
                        .clickable {
                            onApply(pinStyle, pinSizeMode, pinExcitedSizeMode, pinColorMode)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "Apply",
                        style = TextStyle(color = if (colors.accent.luminance() > 0.55f) Color(0xFF0F172A) else Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    if (showColorPicker) {
        MaterialColorPickerDialog(
            title = "Seekbar Pin Color",
            subtitle = "Choose a custom circular pin color for Landscape mode.",
            initialHex = if (pinColorMode.startsWith("#")) pinColorMode else "#FFFFFF",
            defaultColor = trackAccentColor,
            previewMode = ColorPickerPreviewMode.SEEKBAR,
            onColorSelected = { selectedHex ->
                pinColorMode = if (selectedHex.isBlank()) SeekbarPinDefaults.PIN_COLOR_AUTO else selectedHex
                showColorPicker = false
            },
            onDismiss = { showColorPicker = false }
        )
    }
}

@Composable
private fun PinRadiusSliderCard(
    title: String,
    sizeMode: String,
    minDp: Float,
    maxDp: Float,
    fallbackStartDp: Float,
    accentColor: Color,
    textColor: Color,
    mutedColor: Color,
    onSizeModeChange: (String) -> Unit
) {
    val colors = LocalFreedomColors.current
    val parsedDp = parseSeekbarPinRadiusDp(sizeMode, minDp, maxDp)
    val isAuto = parsedDp == null
    val displayDp = parsedDp ?: fallbackStartDp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceContainer)
            .border(1.dp, colors.outlineVariant, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                text = title,
                style = TextStyle(color = mutedColor, fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val autoOnAccent = if (accentColor.luminance() > 0.55f) Color(0xFF0F172A) else Color.White
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (isAuto) accentColor else textColor.copy(alpha = 0.08f))
                        .border(
                            1.dp,
                            if (isAuto) accentColor else textColor.copy(alpha = 0.14f),
                            RoundedCornerShape(50)
                        )
                        .clickable { onSizeModeChange(SeekbarPinDefaults.PIN_SIZE_AUTO) }
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    BasicText(
                        text = "Auto",
                        style = TextStyle(
                            color = if (isAuto) autoOnAccent else textColor,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(accentColor.copy(alpha = 0.16f))
                        .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    BasicText(
                        text = formatSeekbarPinRadiusLabel(sizeMode, minDp, maxDp),
                        style = TextStyle(color = accentColor, fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.text.copy(alpha = 0.08f))
                    .clickable {
                        val base = parsedDp ?: fallbackStartDp
                        val next = (((base - 0.5f) * 10f).roundToInt() / 10f).coerceIn(minDp, maxDp)
                        onSizeModeChange(formatSeekbarPinRadiusValue(next))
                    },
                contentAlignment = Alignment.Center
            ) {
                BasicText("–", style = TextStyle(color = textColor, fontSize = 16.sp, fontWeight = FontWeight.Bold))
            }

            val density = LocalDensity.current
            var trackWidthPx by remember { mutableFloatStateOf(0f) }
            val fraction = ((displayDp - minDp) / (maxDp - minDp)).coerceIn(0f, 1f)
            val knobWidthPx = with(density) { 16.dp.toPx() }
            val knobOffsetDp = with(density) { ((fraction * (trackWidthPx - knobWidthPx)).coerceAtLeast(0f)).toDp() }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .onSizeChanged { trackWidthPx = it.width.toFloat() }
                    .pointerInput(minDp, maxDp) {
                        detectTapGestures { offset ->
                            if (trackWidthPx > 0f) {
                                val f = (offset.x / trackWidthPx).coerceIn(0f, 1f)
                                val raw = minDp + f * (maxDp - minDp)
                                val snapped = ((raw * 10f).roundToInt() / 10f).coerceIn(minDp, maxDp)
                                onSizeModeChange(formatSeekbarPinRadiusValue(snapped))
                            }
                        }
                    }
                    .pointerInput(minDp, maxDp) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            if (trackWidthPx > 0f) {
                                val f = (change.position.x / trackWidthPx).coerceIn(0f, 1f)
                                val raw = minDp + f * (maxDp - minDp)
                                val snapped = ((raw * 10f).roundToInt() / 10f).coerceIn(minDp, maxDp)
                                onSizeModeChange(formatSeekbarPinRadiusValue(snapped))
                            }
                        }
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(colors.text.copy(alpha = 0.15f))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction.coerceAtLeast(0.01f))
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (isAuto) accentColor.copy(alpha = 0.45f) else accentColor)
                )
                Box(
                    modifier = Modifier
                        .offset(x = knobOffsetDp)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (isAuto) accentColor.copy(alpha = 0.65f) else accentColor)
                        .border(2.dp, Color.White, CircleShape)
                )
            }

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.text.copy(alpha = 0.08f))
                    .clickable {
                        val base = parsedDp ?: fallbackStartDp
                        val next = (((base + 0.5f) * 10f).roundToInt() / 10f).coerceIn(minDp, maxDp)
                        onSizeModeChange(formatSeekbarPinRadiusValue(next))
                    },
                contentAlignment = Alignment.Center
            ) {
                BasicText("+", style = TextStyle(color = textColor, fontSize = 16.sp, fontWeight = FontWeight.Bold))
            }
        }
    }
}
