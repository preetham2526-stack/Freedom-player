package com.freedom.player.core.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.ScrollState
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.FreedomPalette

/**
 * Modern Material/YouTube-style Radio Button with an animated outer ring and inner dot.
 */
@Composable
fun MorpheRadioButton(
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    accentColor: Color = LocalFreedomColors.current.accent
) {
    val ringColor by animateColorAsState(
        targetValue = if (selected) accentColor else Color.White.copy(alpha = 0.4f),
        animationSpec = tween(180),
        label = "ringColor"
    )
    val dotSize by animateDpAsState(
        targetValue = if (selected) 10.dp else 0.dp,
        animationSpec = tween(180),
        label = "dotSize"
    )

    val boxModifier = modifier
        .touchTarget()
        .size(22.dp)
        .then(
            if (onClick != null) {
                Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                )
            } else Modifier
        )

    Box(
        modifier = boxModifier
            .border(2.dp, ringColor, CircleShape)
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        if (dotSize > 0.dp) {
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .background(accentColor, CircleShape)
            )
        }
    }
}

/**
 * Modern Morphe-grade Switch Pill with smooth sliding thumb.
 */
@Composable
fun MorpheSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = LocalFreedomColors.current.accent
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) accentColor else Color(0xFF333333),
        animationSpec = tween(200),
        label = "trackColor"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 3.dp,
        animationSpec = tween(200),
        label = "thumbOffset"
    )

    Box(
        modifier = modifier
            .touchTarget()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(46.dp)
                .height(26.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(trackColor)
                .padding(vertical = 3.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(20.dp)
                    .background(Color.White, CircleShape)
            )
        }
    }
}

/**
 * Modern uppercase section label inside category sub-pages.
 */
@Composable
fun MorpheSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    color: Color = LocalFreedomColors.current.accent
) {
    BasicText(
        text = title.uppercase(),
        style = TextStyle(
            color = color,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
        ),
        modifier = modifier.padding(top = 22.dp, bottom = 8.dp)
    )
}

/**
 * Hub Category Card for the main Settings screen.
 */
@Composable
fun MorpheCategoryCard(
    title: String,
    description: String,
    badgeCount: String,
    icon: String = "",
    iconRes: Int? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalFreedomColors.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surface)
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Leading badge container with authentic Morphe vector support
        Box(
            modifier = Modifier
                .size(38.dp)
                .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (iconRes != null) {
                Image(
                    painter = painterResource(id = iconRes),
                    contentDescription = title,
                    colorFilter = ColorFilter.tint(colors.text),
                    modifier = Modifier.size(22.dp)
                )
            } else {
                BasicText(
                    text = icon,
                    style = TextStyle(fontSize = 18.sp)
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    text = title,
                    style = TextStyle(
                        color = colors.text,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                if (badgeCount.isNotBlank()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        BasicText(
                            text = badgeCount,
                            style = TextStyle(color = Color.LightGray, fontSize = 11.sp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            BasicText(
                text = description,
                style = TextStyle(color = Color.Gray, fontSize = 12.sp)
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        BasicText(
            text = "›",
            style = TextStyle(color = Color.Gray.copy(alpha = 0.8f), fontSize = 22.sp)
        )
    }
}

/**
 * Modern Material 3 Grouped Settings Container Card.
 * Wraps rows/switches inside an elevated, softly contoured container with 16dp rounded corners,
 * subtle outlineVariant border, and optional category title.
 */
@Composable
fun M3SettingsGroupCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    titleColor: Color = Color.Unspecified,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalFreedomColors.current
    val resolvedTitleColor = if (titleColor != Color.Unspecified) titleColor else colors.textSecondary

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        if (!title.isNullOrBlank()) {
            BasicText(
                text = title.uppercase(),
                style = TextStyle(
                    color = resolvedTitleColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.8.sp
                ),
                modifier = Modifier.padding(start = 12.dp, bottom = 8.dp, top = 6.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(colors.surfaceContainer)
                .padding(horizontal = 14.dp, vertical = 4.dp),
            content = content
        )
    }
}

/**
 * Hairline divider for separating items inside an M3SettingsGroupCard.
 */
@Composable
fun M3CardDivider(modifier: Modifier = Modifier) {
    val colors = LocalFreedomColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(0.6.dp)
            .background(colors.outlineVariant)
    )
}

val LocalHighlightedSettingId = compositionLocalOf<String?> { null }

/**
 * Standard calm trailing value for settings preference rows (e.g. "Auto ›", "1080p ›").
 * Adheres to strict typography discipline: calm textSecondary tone, normal weight, subtle chevron.
 */
@Composable
fun MorpheTrailingValue(
    text: String,
    showChevron: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = LocalFreedomColors.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicText(
            text = text,
            style = TextStyle(
                color = colors.textSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (showChevron) {
            Spacer(modifier = Modifier.width(6.dp))
            BasicText(
                text = "›",
                style = TextStyle(
                    color = colors.textSecondary.copy(alpha = 0.5f),
                    fontSize = 18.sp
                )
            )
        }
    }
}

/**
 * Standard Morphe Preference Row used inside category sub-pages and search results.
 * Supports optional leading 24dp vector icon, customizable trailing slot, and enabled states.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun MorphePreferenceRow(
    title: String,
    description: String = "",
    iconRes: Int? = null,
    iconTint: Color? = null,
    iconInBox: Boolean = false,
    trailingValue: String? = null,
    showChevron: Boolean = false,
    enabled: Boolean = true,
    isHighlighted: Boolean = false,
    settingId: String? = null,
    modifier: Modifier = Modifier,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val colors = LocalFreedomColors.current
    val targetSettingId = LocalHighlightedSettingId.current
    val isTarget = isSettingMatch(targetSettingId, settingId, title) || isHighlighted

    val bringIntoViewRequester = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
    val highlightAnim = remember { androidx.compose.animation.core.Animatable(0f) }

    LaunchedEffect(isTarget) {
        if (isTarget) {
            // Wait for category/subpage slide-in transition to finish
            kotlinx.coroutines.delay(240L)
            try {
                bringIntoViewRequester.bringIntoView()
            } catch (e: Exception) {
                // Safe fallback if not yet measured
            }
            kotlinx.coroutines.delay(80L)
            // Double accent pulse: 0 -> 1 -> 0 -> 1 -> 0 over ~1.2s
            highlightAnim.snapTo(0f)
            highlightAnim.animateTo(1f, androidx.compose.animation.core.tween(260, easing = androidx.compose.animation.core.FastOutSlowInEasing))
            highlightAnim.animateTo(0f, androidx.compose.animation.core.tween(260, easing = androidx.compose.animation.core.FastOutSlowInEasing))
            highlightAnim.animateTo(1f, androidx.compose.animation.core.tween(260, easing = androidx.compose.animation.core.FastOutSlowInEasing))
            highlightAnim.animateTo(0f, androidx.compose.animation.core.tween(320, easing = androidx.compose.animation.core.FastOutSlowInEasing))
        } else {
            highlightAnim.snapTo(0f)
        }
    }

    val rowModifier = modifier
        .fillMaxWidth()
        .bringIntoViewRequester(bringIntoViewRequester)
        .alpha(if (enabled) 1f else 0.45f)
        .then(
            if (highlightAnim.value > 0.01f) {
                Modifier
                    .background(colors.accent.copy(alpha = highlightAnim.value * 0.22f), RoundedCornerShape(12.dp))
                    .border((1.2 * highlightAnim.value).dp, colors.accent.copy(alpha = highlightAnim.value * 0.85f), RoundedCornerShape(12.dp))
            } else Modifier
        )
        .then(
            if (onClick != null && enabled) {
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onClick() }
            } else Modifier
        )
        .padding(vertical = 12.dp, horizontal = 4.dp)

    Row(
        modifier = rowModifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (iconRes != null) {
            if (iconInBox) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = iconRes),
                        contentDescription = title,
                        colorFilter = ColorFilter.tint(iconTint ?: colors.text),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
            } else {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .padding(end = 12.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Image(
                        painter = painterResource(id = iconRes),
                        contentDescription = title,
                        colorFilter = ColorFilter.tint(iconTint ?: colors.text.copy(alpha = 0.75f)),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = if (trailingContent != null || !trailingValue.isNullOrBlank() || showChevron) 12.dp else 0.dp)
        ) {
            BasicText(
                text = title,
                style = TextStyle(color = colors.text, fontSize = 15.5.sp, fontWeight = FontWeight.Medium),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (description.isNotBlank()) {
                Spacer(modifier = Modifier.height(3.dp))
                BasicText(
                    text = description,
                    style = TextStyle(color = colors.textSecondary, fontSize = 12.5.sp, lineHeight = 17.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (trailingContent != null) {
            trailingContent()
        } else if (!trailingValue.isNullOrBlank()) {
            MorpheTrailingValue(text = trailingValue, showChevron = showChevron)
        } else if (showChevron) {
            BasicText(
                text = "›",
                style = TextStyle(color = colors.textSecondary.copy(alpha = 0.5f), fontSize = 18.sp)
            )
        }
    }
}

/**
 * Morphe Color Dot Widget: 18dp swatch indicator with 1.5dp border that opens a modal color picker.
 */
@Composable
fun MorpheColorDotWidget(
    selectedColorHex: String,
    onColorSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Accent Color",
    onResetDefault: (() -> Unit)? = null
) {
    var showDialog by remember { mutableStateOf(false) }
    val parsedColor = remember(selectedColorHex) {
        runCatching {
            Color(android.graphics.Color.parseColor(selectedColorHex))
        }.getOrDefault(FreedomPalette.DangerRed)
    }

    Box(
        modifier = modifier
            .touchTarget()
            .clickable { showDialog = true },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(parsedColor)
                .border(1.5.dp, Color.White.copy(alpha = 0.35f), CircleShape)
        )
    }

    if (showDialog) {
        MorpheColorPickerDialog(
            title = title,
            currentColorHex = selectedColorHex,
            onColorSelected = {
                onColorSelected(it)
                showDialog = false
            },
            onDismiss = { showDialog = false },
            onResetDefault = onResetDefault
        )
    }
}

/**
 * Morphe Color Picker & RGB/A Studio Dialog with YouTube/Material curated swatches,
 * dynamic RGB step sliders, live preview chip, and custom hex input.
 */
@Composable
fun MorpheColorPickerDialog(
    title: String,
    currentColorHex: String,
    onColorSelected: (String) -> Unit,
    onDismiss: () -> Unit,
    onResetDefault: (() -> Unit)? = null
) {
    val colors = LocalFreedomColors.current
    val presets = remember {
        listOf(
            "#FF0000" to "YouTube Red",
            "#3EA6FF" to "Morphe Blue",
            "#00BFA5" to "Teal",
            "#FFB300" to "Amber",
            "#AB47BC" to "Purple",
            "#FF5252" to "Coral",
            "#4CAF50" to "Emerald",
            "#FFFFFF" to "Pure White"
        )
    }

    fun parseRgb(hex: String): Triple<Int, Int, Int> {
        val clean = hex.removePrefix("#")
        return try {
            val num = clean.toLong(16)
            if (clean.length == 6) {
                Triple(((num shr 16) and 0xFF).toInt(), ((num shr 8) and 0xFF).toInt(), (num and 0xFF).toInt())
            } else if (clean.length == 8) {
                Triple(((num shr 16) and 0xFF).toInt(), ((num shr 8) and 0xFF).toInt(), (num and 0xFF).toInt())
            } else {
                Triple(62, 166, 255)
            }
        } catch (e: NumberFormatException) {
            Triple(62, 166, 255)
        } catch (e: IllegalArgumentException) {
            Triple(62, 166, 255)
        }
    }

    val initialRgb = remember(currentColorHex) { parseRgb(currentColorHex) }
    var r by remember { mutableStateOf(initialRgb.first) }
    var g by remember { mutableStateOf(initialRgb.second) }
    var b by remember { mutableStateOf(initialRgb.third) }
    var customHex by remember { mutableStateOf(currentColorHex.ifBlank { "#3EA6FF" }) }

    fun updateFromRgb(newR: Int, newG: Int, newB: Int) {
        r = newR.coerceIn(0, 255)
        g = newG.coerceIn(0, 255)
        b = newB.coerceIn(0, 255)
        customHex = String.format("#%02X%02X%02X", r, g, b)
    }

    fun updateFromHex(hexStr: String) {
        customHex = hexStr
        val clean = hexStr.removePrefix("#")
        if (clean.length == 6 || clean.length == 8) {
            val (pr, pg, pb) = parseRgb(hexStr)
            r = pr
            g = pg
            b = pb
        }
    }

    val activeColor = remember(r, g, b) { Color(r, g, b) }
    val isLightColor = remember(r, g, b) { (0.299 * r + 0.587 * g + 0.114 * b) > 160.0 }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.90f)
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surfaceContainerHigh)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(28.dp))
                .padding(22.dp)
        ) {
            BasicText(
                text = title,
                style = TextStyle(color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Live Color Preview Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(activeColor)
                        .border(1.5.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicText(
                            text = customHex.uppercase(),
                            style = TextStyle(
                                color = if (isLightColor) Color.Black else Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        BasicText(
                            text = "RGB($r, $g, $b)",
                            style = TextStyle(
                                color = (if (isLightColor) Color.Black else Color.White).copy(alpha = 0.8f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                }

                // Curated Presets
                BasicText(
                    text = "CURATED PRESETS",
                    style = TextStyle(color = colors.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.chunked(4).forEach { rowPresets ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            rowPresets.forEach { (hex, _) ->
                                val swatchColor = runCatching {
                                    Color(android.graphics.Color.parseColor(hex))
                                }.getOrDefault(Color.Gray)
                                val isSelected = hex.equals(customHex, ignoreCase = true)

                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = if (isSelected) colors.text else Color.White.copy(alpha = 0.2f),
                                            shape = CircleShape
                                        )
                                        .clickable { updateFromHex(hex) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        BasicText(
                                            text = "✓",
                                            style = TextStyle(
                                                color = if (hex == "#FFFFFF") Color.Black else Color.White,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // RGB Precision Studio Sliders
                BasicText(
                    text = "RGB PRECISION STUDIO",
                    style = TextStyle(color = colors.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                )

                ColorChannelSlider(
                    label = "RED",
                    value = r,
                    channelColor = Color(0xFFFF5252),
                    onValueChange = { updateFromRgb(it, g, b) }
                )

                ColorChannelSlider(
                    label = "GREEN",
                    value = g,
                    channelColor = Color(0xFF4CAF50),
                    onValueChange = { updateFromRgb(r, it, b) }
                )

                ColorChannelSlider(
                    label = "BLUE",
                    value = b,
                    channelColor = Color(0xFF448AFF),
                    onValueChange = { updateFromRgb(r, g, it) }
                )

                // Hex input
                BasicText(
                    text = "HEX COLOR CODE",
                    style = TextStyle(color = colors.onSurfaceVariant, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.text.copy(alpha = 0.06f))
                        .border(1.dp, colors.outlineVariant, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicText(
                        text = "#",
                        style = TextStyle(color = colors.accent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    BasicTextField(
                        value = customHex.removePrefix("#"),
                        onValueChange = { updateFromHex("#${it.take(8)}") },
                        textStyle = TextStyle(color = colors.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                        cursorBrush = SolidColor(colors.accent),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Action Buttons Bar
            val onAccentColor = if (colors.accent.luminance() > 0.55f) Color(0xFF0F172A) else Color.White
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onResetDefault != null) {
                    Box(
                        modifier = Modifier
                            .touchTarget(minHeight = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(colors.text.copy(alpha = 0.08f))
                            .clickable {
                                onResetDefault()
                                onDismiss()
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            text = "RESET DEFAULT",
                            maxLines = 1,
                            style = TextStyle(color = colors.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .touchTarget(minHeight = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onDismiss() }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            text = "CANCEL",
                            maxLines = 1,
                            style = TextStyle(color = colors.onSurfaceVariant, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Box(
                        modifier = Modifier
                            .touchTarget(minHeight = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(colors.accent)
                            .clickable {
                                if (customHex.isNotBlank()) onColorSelected(customHex)
                            }
                            .padding(horizontal = 18.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            text = "APPLY",
                            maxLines = 1,
                            style = TextStyle(color = onAccentColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorChannelSlider(
    label: String,
    value: Int,
    channelColor: Color,
    onValueChange: (Int) -> Unit
) {
    val currentOnValueChange by rememberUpdatedState(onValueChange)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                text = label,
                style = TextStyle(color = channelColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            )
            BasicText(
                text = "$value",
                style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        val fraction = (value / 255f).coerceIn(0f, 1f)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val newFrac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        currentOnValueChange((newFrac * 255f).toInt())
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val newFrac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        currentOnValueChange((newFrac * 255f).toInt())
                    }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            val totalWidth = maxWidth
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(2.dp))
            )
            Box(
                modifier = Modifier
                    .width(totalWidth * fraction)
                    .height(4.dp)
                    .background(channelColor, RoundedCornerShape(2.dp))
            )
            val thumbOffset = ((totalWidth - 16.dp) * fraction).coerceAtLeast(0.dp)
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(16.dp)
                    .background(Color.White, CircleShape)
                    .border(2.dp, channelColor, CircleShape)
            )
        }
    }
}

/**
 * Morphe Segmented Step Slider for numeric settings (e.g. seek duration, controls timeout).
 */
@Composable
fun MorpheSegmentedSlider(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    unitSuffix: String = "",
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalFreedomColors.current
    val currentOnValueChange by rememberUpdatedState(onValueChange)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                text = "${value.toInt()}$unitSuffix",
                style = TextStyle(color = colors.accent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            )
        }

        val fraction = if (range.endInclusive > range.start) {
            ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
        } else 0f

        Spacer(modifier = Modifier.height(6.dp))

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .pointerInput(range, steps) {
                    detectTapGestures { offset ->
                        val newFrac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        val rawValue = range.start + newFrac * (range.endInclusive - range.start)
                        val stepped = if (steps > 0) {
                            val stepSize = (range.endInclusive - range.start) / (steps + 1)
                            range.start + Math.round((rawValue - range.start) / stepSize) * stepSize
                        } else rawValue
                        currentOnValueChange(stepped.coerceIn(range.start, range.endInclusive))
                    }
                }
                .pointerInput(range, steps) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val newFrac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        val rawValue = range.start + newFrac * (range.endInclusive - range.start)
                        val stepped = if (steps > 0) {
                            val stepSize = (range.endInclusive - range.start) / (steps + 1)
                            range.start + Math.round((rawValue - range.start) / stepSize) * stepSize
                        } else rawValue
                        currentOnValueChange(stepped.coerceIn(range.start, range.endInclusive))
                    }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            val totalWidth = maxWidth
            // Background track
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(2.dp))
            )
            // Active progress fill
            Box(
                modifier = Modifier
                    .width(totalWidth * fraction)
                    .height(4.dp)
                    .background(colors.accent, RoundedCornerShape(2.dp))
            )
            // Thumb knob
            Box(
                modifier = Modifier
                    .offset(x = (totalWidth * fraction) - 8.dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(colors.accent)
                    .border(2.dp, Color.White, CircleShape)
            )
        }
    }
}

data class MorpheRadioOption<T>(
    val key: T,
    val title: String,
    val subtitle: String? = null,
    val trailingContent: (@Composable () -> Unit)? = null
)

/**
 * Jitter-Free GPU Scrollbar Indicator rendered via Modifier.drawWithContent.
 * Inspects ScrollState directly on the draw pass with 0 recompositions.
 */
fun Modifier.morpheScrollbar(
    scrollState: ScrollState,
    color: Color = Color.White.copy(alpha = 0.38f),
    width: Dp = 3.5.dp
): Modifier = this.drawWithContent {
    drawContent()
    val totalHeight = size.height
    val maxScroll = scrollState.maxValue.toFloat()
    if (maxScroll > 0f) {
        val viewportHeight = totalHeight
        val contentHeight = maxScroll + viewportHeight
        val thumbHeight = (viewportHeight / contentHeight * viewportHeight).coerceIn(36f, viewportHeight)
        val scrollRatio = scrollState.value.toFloat() / maxScroll
        val thumbTop = scrollRatio * (viewportHeight - thumbHeight)
        val barWidth = width.toPx()
        val cornerRadius = barWidth / 2f

        drawRoundRect(
            color = color,
            topLeft = Offset(size.width - barWidth - 3f, thumbTop),
            size = Size(barWidth, thumbHeight),
            cornerRadius = CornerRadius(cornerRadius, cornerRadius)
        )
    }
}


/**
 * Authentic Morphe Floating Selector Panel (CustomDialog benchmark from Morphe patches).
 * Features 90% screen width, wrap-content height capped at 560dp, 28dp corner radius,
 * left-aligned 24dp checkmark slot (✓), zero clunky radio circles, and full-width cancel capsule.
 */
@Composable
fun <T> MorpheRadioChoiceDialog(
    title: String,
    description: String? = null,
    options: List<MorpheRadioOption<T>>,
    selectedKey: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalFreedomColors.current
    val scrollState = rememberScrollState()

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .heightIn(max = 560.dp)
                .wrapContentHeight()
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surfaceContainerHigh)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(28.dp))
                .padding(22.dp)
        ) {
            BasicText(
                text = title,
                style = TextStyle(color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            )

            if (!description.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                BasicText(
                    text = description,
                    style = TextStyle(color = colors.onSurfaceVariant, fontSize = 13.sp, lineHeight = 18.sp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .morpheScrollbar(scrollState)
                    .verticalScroll(scrollState)
            ) {
                options.forEach { option ->
                    val isSelected = (option.key == selectedKey)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) colors.accent.copy(alpha = 0.10f) else Color.Transparent)
                            .clickable { onSelect(option.key) }
                            .padding(vertical = 11.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left-aligned 24dp checkmark slot matching morphe_custom_list_item_checked.xml
                        Box(
                            modifier = Modifier.size(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                BasicText(
                                    text = "✓",
                                    style = TextStyle(
                                        color = colors.accent,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            BasicText(
                                text = option.title,
                                style = TextStyle(
                                    color = if (isSelected) colors.accent else colors.text,
                                    fontSize = 15.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            )
                            if (!option.subtitle.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                BasicText(
                                    text = option.subtitle,
                                    style = TextStyle(
                                        color = if (isSelected) colors.accent.copy(alpha = 0.80f) else colors.onSurfaceVariant,
                                        fontSize = 12.sp
                                    )
                                )
                            }
                        }

                        if (option.trailingContent != null) {
                            Spacer(modifier = Modifier.width(10.dp))
                            option.trailingContent.invoke()
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Full-Width Cancel Capsule Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .touchTarget(minHeight = 48.dp)
                    .clip(RoundedCornerShape(21.dp))
                    .background(colors.text.copy(alpha = 0.08f))
                    .clickable { onDismiss() },
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    text = "Cancel",
                    style = TextStyle(
                        color = colors.text,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }
        }
    }
}

/**
 * Modern App Icon Selector Dialog with rich visual preview cards.
 */
data class MorpheThemeItem(
    val key: String,
    val title: String,
    val description: String,
    val background: Color,
    val surface: Color,
    val accent: Color
)

/**
 * Authentic Morphe Theme Palette Dialog.
 * Displays 34dp circular swatches, checkmark selection (✓), auto-scroll to active,
 * clean titles without hex noise, and full-width capsule cancel button.
 */
@Composable
fun MorpheThemePaletteDialog(
    selectedThemeKey: String,
    onSelectTheme: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalFreedomColors.current
    val themes = remember {
        listOf(
            MorpheThemeItem("dark", "Cinema Dark (Default)", "Deep slate navy with calm Cinema Azure accent", Color(0xFF0B0E14), Color(0xFF161B26), Color(0xFF0A84FF)),
            MorpheThemeItem("oled", "Pure Black (OLED)", "Pure black for maximum OLED battery saving", Color(0xFF000000), Color(0xFF0C0D10), Color(0xFF0A84FF)),
            MorpheThemeItem("monochrome", "Studio Monochrome", "Obsidian black & crisp silver-white studio palette", Color(0xFF090A0C), Color(0xFF121418), Color(0xFFF3F4F6)),
            MorpheThemeItem("charcoal", "Studio Charcoal", "Dark graphite charcoal with balanced cool blue", Color(0xFF141416), Color(0xFF1D1E22), Color(0xFF60A5FA)),
            MorpheThemeItem("warm", "Warm Sepia", "Cozy warm tone with soft gold amber", Color(0xFF141210), Color(0xFF1D1916), Color(0xFFE5A93C)),
            MorpheThemeItem("fossify", "Fossify Slate", "Deep graphite canvas with teal-slate chrome & sky accent", Color(0xFF121417), Color(0xFF1A1D21), Color(0xFF3498DB)),
            MorpheThemeItem("plum", "Editorial Plum", "Deep eggplant velvet with soft orchid accent", Color(0xFF130E18), Color(0xFF1E1626), Color(0xFFC084FC)),
            MorpheThemeItem("sapphire", "Midnight Sapphire", "Rich abyssal navy with electric cyan accent", Color(0xFF07111E), Color(0xFF0E1D30), Color(0xFF38BDF8)),
            MorpheThemeItem("emerald", "Emerald Forest", "Deep pine slate with crisp mint emerald", Color(0xFF091410), Color(0xFF11221B), Color(0xFF34D399)),
            MorpheThemeItem("crimson", "Crimson Velvet", "Dark theater obsidian with warm rose crimson", Color(0xFF160B0E), Color(0xFF231217), Color(0xFFFB7185)),
            MorpheThemeItem("light", "Clean Light", "Bright minimalist daytime theme", Color(0xFFF8F9FA), Color(0xFFFFFFFF), Color(0xFF0A84FF))
        )
    }

    val normalizedKey = when (selectedThemeKey.lowercase()) {
        "oled" -> "oled"
        "monochrome", "studio_monochrome" -> "monochrome"
        "charcoal", "deus", "jellybeans" -> "charcoal"
        "warm", "sepia", "gruvbox", "solarized", "gotham" -> "warm"
        "fossify", "fossify_slate" -> "fossify"
        "plum" -> "plum"
        "sapphire" -> "sapphire"
        "emerald" -> "emerald"
        "crimson" -> "crimson"
        "light" -> "light"
        else -> "dark"
    }

    val selectedIndex = remember(normalizedKey) {
        themes.indexOfFirst { it.key.equals(normalizedKey, ignoreCase = true) }.coerceAtLeast(0)
    }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState(
        initialFirstVisibleItemIndex = (selectedIndex - 1).coerceAtLeast(0)
    )

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 580.dp)
                .wrapContentHeight()
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surfaceContainerHigh)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(28.dp))
                .padding(22.dp)
        ) {
            BasicText(
                text = "App Theme & Palette",
                style = TextStyle(color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            )

            Spacer(modifier = Modifier.height(4.dp))
            BasicText(
                text = "Select your preferred color theme across FreedomPlayer.",
                style = TextStyle(color = colors.onSurfaceVariant, fontSize = 13.sp, lineHeight = 18.sp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            androidx.compose.foundation.lazy.LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(themes) { item ->
                    val isSelected = item.key.equals(normalizedKey, ignoreCase = true)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) colors.accent.copy(alpha = 0.12f) else Color.Transparent)
                            .border(
                                width = if (isSelected) 1.dp else 0.dp,
                                color = if (isSelected) colors.accent.copy(alpha = 0.35f) else Color.Transparent,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelectTheme(item.key) }
                            .padding(vertical = 10.dp, horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left checkmark slot (20dp)
                        Box(
                            modifier = Modifier.size(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                BasicText(
                                    text = "✓",
                                    style = TextStyle(color = colors.accent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // 34dp Circular Theme Swatch
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(item.background)
                                .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(item.accent)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            BasicText(
                                text = item.title,
                                style = TextStyle(
                                    color = if (isSelected) colors.accent else colors.text,
                                    fontSize = 14.5.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            BasicText(
                                text = item.description,
                                style = TextStyle(
                                    color = if (isSelected) colors.accent.copy(alpha = 0.8f) else colors.onSurfaceVariant,
                                    fontSize = 11.5.sp,
                                    lineHeight = 15.sp
                                ),
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }

                        // Trailing 3-dot preview
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.text.copy(alpha = 0.06f))
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(item.background).border(0.5.dp, colors.outlineVariant, CircleShape))
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(item.surface))
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(item.accent))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Full-Width Cancel Capsule Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .touchTarget(minHeight = 48.dp)
                    .clip(RoundedCornerShape(21.dp))
                    .background(colors.text.copy(alpha = 0.08f))
                    .clickable { onDismiss() },
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    text = "Cancel",
                    style = TextStyle(color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                )
            }
        }
    }
}

/**
 * Modern App Icon Selector Dialog with rich visual preview cards,
 * wrapped title/badge constraint to eliminate letter-wrapping,
 * vertical scroll capped at 480dp with Morphe scrollbar, and full-width close capsule.
 */
@Composable
fun AppIconSelectorDialog(
    currentIconId: String,
    onSelectIcon: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalFreedomColors.current
    val icons = com.freedom.player.core.ui.settings.AppIconManager.icons
    val scrollState = rememberScrollState()

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 580.dp)
                .wrapContentHeight()
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surfaceContainerHigh)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(28.dp))
                .padding(24.dp)
        ) {
            BasicText(
                text = "App Icon",
                style = TextStyle(color = colors.text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            )

            Spacer(modifier = Modifier.height(4.dp))
            BasicText(
                text = "Choose your custom launcher icon. It will update on your home screen and app drawer.",
                style = TextStyle(color = colors.onSurfaceVariant, fontSize = 12.5.sp, lineHeight = 17.sp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .morpheScrollbar(scrollState)
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                icons.forEach { icon ->
                    val isSelected = (icon.id == currentIconId)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected) colors.accent.copy(alpha = 0.12f)
                                else colors.surfaceContainer
                            )
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) colors.accent else colors.outlineVariant,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onSelectIcon(icon.id) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = icon.previewResId),
                            contentDescription = icon.title,
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, colors.outlineVariant, RoundedCornerShape(12.dp))
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BasicText(
                                    text = icon.title,
                                    style = TextStyle(
                                        color = if (isSelected) colors.accent else colors.text,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (icon.badge.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .background(
                                                if (isSelected) colors.accent.copy(alpha = 0.2f)
                                                else colors.text.copy(alpha = 0.08f),
                                                RoundedCornerShape(4.dp)
                                            )
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        BasicText(
                                            text = icon.badge,
                                            style = TextStyle(
                                                color = if (isSelected) colors.accent else colors.onSurfaceVariant,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(3.dp))

                            BasicText(
                                text = icon.subtitle,
                                style = TextStyle(
                                    color = colors.textSecondary,
                                    fontSize = 11.5.sp,
                                    lineHeight = 15.sp
                                )
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        MorpheRadioButton(
                            selected = isSelected,
                            onClick = { onSelectIcon(icon.id) },
                            accentColor = colors.accent
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Full-Width Close Capsule Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .touchTarget(minHeight = 48.dp)
                    .clip(RoundedCornerShape(21.dp))
                    .background(colors.text.copy(alpha = 0.08f))
                    .clickable { onDismiss() },
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    text = "Close",
                    style = TextStyle(color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                )
            }
        }
    }
}

/**
 * Authentic Morphe Confirmation Dialog with message and Destructive / Accent action button.
 */
@Composable
fun MorpheConfirmationDialog(
    title: String,
    message: String,
    confirmButtonText: String = "CONFIRM",
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalFreedomColors.current

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surfaceContainerHigh)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(28.dp))
                .padding(24.dp)
        ) {
            BasicText(
                text = title,
                style = TextStyle(color = colors.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            )

            Spacer(modifier = Modifier.height(10.dp))

            BasicText(
                text = message,
                style = TextStyle(color = colors.onSurfaceVariant, fontSize = 14.sp, lineHeight = 20.sp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(42.dp)
                        .touchTarget(minHeight = 48.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onDismiss() }
                        .padding(horizontal = 16.dp)
                ) {
                    BasicText(
                        text = "CANCEL",
                        style = TextStyle(color = colors.onSurfaceVariant, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                val buttonBg = if (isDestructive) FreedomPalette.DangerRed else colors.accent
                val confirmTextColor = if (isDestructive || colors.accent.luminance() <= 0.55f) Color.White else Color(0xFF0F172A)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(42.dp)
                        .touchTarget(minHeight = 48.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(buttonBg)
                        .clickable {
                            onConfirm()
                            onDismiss()
                        }
                        .padding(horizontal = 20.dp)
                ) {
                    BasicText(
                        text = confirmButtonText,
                        style = TextStyle(color = confirmTextColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}


