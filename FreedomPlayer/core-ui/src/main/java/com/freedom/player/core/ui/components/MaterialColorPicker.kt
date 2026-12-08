package com.freedom.player.core.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.freedom.player.core.ui.LocalFreedomColors
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Curated Material Design 3 soft-matte tonal swatches (Tone 65–75).
 * Calibrated specifically for dark mode surfaces so icons and accents look
 * refined, balanced, and never harsh or piercing to the eyes.
 */
data class M3ColorSwatch(
    val name: String,
    val hex: String
)

val M3_PRESET_SWATCHES = listOf(
    M3ColorSwatch("Muted Amber", "#D4A373"),
    M3ColorSwatch("Frosted Slate", "#5B9EA6"),
    M3ColorSwatch("Calm Cobalt", "#569CD6"),
    M3ColorSwatch("Kanagawa Indigo", "#7E9CD8"),
    M3ColorSwatch("Sage Mint", "#689F84"),
    M3ColorSwatch("Gotham Teal", "#2AA889"),
    M3ColorSwatch("Dusky Lavender", "#8F82A8"),
    M3ColorSwatch("Cornflower", "#89B4FA"),
    M3ColorSwatch("Warm Steel", "#88A9C3"),
    M3ColorSwatch("Soft Coral", "#E07A5F"),
    M3ColorSwatch("Peach Nectar", "#F2A365"),
    M3ColorSwatch("Rose Crimson", "#D9727F"),
    M3ColorSwatch("Solarized Cyan", "#2AA198"),
    M3ColorSwatch("Gruvbox Aqua", "#83A598"),
    M3ColorSwatch("Glacial Blue", "#84A0C6"),
    M3ColorSwatch("Titanium Cream", "#DCD7BA")
)

enum class ColorPickerPreviewMode {
    FOLDER,
    SEEKBAR,
    VOLUME,
    BRIGHTNESS,
    ACCENT,
    SUBTITLE
}

/**
 * Universal Material Design 3 Color Picker Dialog.
 *
 * Features:
 * 1. Option A Interactive Color Circle (HSV 2D Disc): Drag on the spot for instant continuous color picking.
 * 2. Lightness / Value slider for tone softness.
 * 3. Live Contextual Preview Card (Folder silhouette, Seekbar track, Volume, Brightness, or Accent).
 * 4. Curated M3 soft-matte preset chips.
 * 5. Retained manual HEX input box for precise code entry.
 * 6. 1-tap "Reset Default" button.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MaterialColorPickerDialog(
    title: String = "Color Picker",
    subtitle: String = "Choose an eye-friendly, balanced tone on the spot.",
    initialHex: String = "",
    defaultColor: Color,
    previewMode: ColorPickerPreviewMode = ColorPickerPreviewMode.FOLDER,
    onColorSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalFreedomColors.current
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()

    // Parse initial color into HSV components
    fun colorToHsv(color: Color): FloatArray {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(color.toArgb(), hsv)
        return hsv
    }

    val initialParsedColor = remember(initialHex, defaultColor) {
        if (initialHex.isNotBlank() && initialHex.startsWith("#")) {
            runCatching { Color(android.graphics.Color.parseColor(initialHex)) }.getOrDefault(defaultColor)
        } else {
            defaultColor
        }
    }

    val initialHsv = remember(initialParsedColor) { colorToHsv(initialParsedColor) }

    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember { mutableFloatStateOf(initialHsv[1]) }
    var lightness by remember { mutableFloatStateOf(if (initialHsv[2] > 0.05f) initialHsv[2] else 0.85f) }

    var selectedHex by remember { mutableStateOf(initialHex.uppercase()) }
    var customHexInput by remember {
        mutableStateOf(if (initialHex.isNotBlank()) initialHex.uppercase() else "")
    }

    fun hsvToHex(h: Float, s: Float, v: Float): String {
        val argb = android.graphics.Color.HSVToColor(floatArrayOf(h, s, v))
        return String.format("#%06X", 0xFFFFFF and argb)
    }

    fun updateColorFromHsv(h: Float, s: Float, v: Float) {
        hue = h
        saturation = s.coerceIn(0f, 1f)
        lightness = v.coerceIn(0.15f, 1f)
        val hex = hsvToHex(hue, saturation, lightness)
        selectedHex = hex
        customHexInput = hex
    }

    val activeColor = remember(hue, saturation, lightness, selectedHex, defaultColor) {
        if (selectedHex.isNotBlank() && selectedHex.startsWith("#")) {
            runCatching { Color(android.graphics.Color.parseColor(selectedHex)) }.getOrDefault(
                Color.hsv(hue, saturation, lightness)
            )
        } else {
            defaultColor
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 660.dp)
                .wrapContentHeight()
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surfaceContainerHigh)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(28.dp))
                .padding(22.dp)
        ) {
            // Header: Title + Subtitle
            BasicText(
                text = title,
                style = TextStyle(
                    color = colors.text,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            BasicText(
                text = subtitle,
                style = TextStyle(
                    color = colors.onSurfaceVariant,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Scrollable Content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(scrollState),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 1. Live Contextual Preview Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceContainerLow)
                        .border(1.dp, colors.outlineVariant, RoundedCornerShape(16.dp))
                        .padding(vertical = 12.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when (previewMode) {
                        ColorPickerPreviewMode.FOLDER -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                FolderIcon(
                                    color = activeColor,
                                    modifier = Modifier.size(width = 54.dp, height = 40.dp)
                                )
                                Column {
                                    BasicText(
                                        text = "Folder Preview",
                                        style = TextStyle(
                                            color = colors.text,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    )
                                    BasicText(
                                        text = if (selectedHex.isBlank()) "Theme Default" else selectedHex,
                                        style = TextStyle(
                                            color = activeColor,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    )
                                }
                            }
                        }
                        ColorPickerPreviewMode.SEEKBAR -> {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    BasicText(
                                        text = "Seekbar Preview",
                                        style = TextStyle(color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    )
                                    BasicText(
                                        text = if (selectedHex.isBlank()) "Default" else selectedHex,
                                        style = TextStyle(color = activeColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color.White.copy(alpha = 0.20f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.65f)
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(activeColor)
                                    )
                                }
                            }
                        }
                        ColorPickerPreviewMode.VOLUME -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(activeColor.copy(alpha = 0.20f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        text = "VOL",
                                        style = TextStyle(color = activeColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        BasicText(
                                            text = "Volume Swipe HUD",
                                            style = TextStyle(color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                        )
                                        BasicText(
                                            text = "12/15",
                                            style = TextStyle(color = activeColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(Color.White.copy(alpha = 0.20f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.80f)
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(activeColor)
                                        )
                                    }
                                }
                            }
                        }
                        ColorPickerPreviewMode.BRIGHTNESS -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(activeColor.copy(alpha = 0.20f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        text = "BRI",
                                        style = TextStyle(color = activeColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        BasicText(
                                            text = "Brightness Swipe HUD",
                                            style = TextStyle(color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                        )
                                        BasicText(
                                            text = "9/15",
                                            style = TextStyle(color = activeColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(Color.White.copy(alpha = 0.20f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.60f)
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(activeColor)
                                        )
                                    }
                                }
                            }
                        }
                        ColorPickerPreviewMode.ACCENT -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(activeColor)
                                        .border(2.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                )
                                Column {
                                    BasicText(
                                        text = "Custom Accent Preview",
                                        style = TextStyle(color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                    )
                                    BasicText(
                                        text = if (selectedHex.isBlank()) "Theme Preset" else selectedHex,
                                        style = TextStyle(color = activeColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                        ColorPickerPreviewMode.SUBTITLE -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.Black.copy(alpha = 0.75f))
                                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                                    .padding(vertical = 12.dp, horizontal = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    BasicText(
                                        text = "The quick brown fox jumps over the lazy dog",
                                        style = TextStyle(
                                            color = activeColor,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    BasicText(
                                        text = if (selectedHex.isBlank()) "Default (#FFFFFF)" else selectedHex,
                                        style = TextStyle(
                                            color = Color.White.copy(alpha = 0.55f),
                                            fontSize = 11.sp
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 2. Interactive Color Circle (Option A HSV Continuous Disc)
                InteractiveColorWheel(
                    hue = hue,
                    saturation = saturation,
                    lightness = lightness,
                    onHsvChange = { newHue, newSat ->
                        updateColorFromHsv(newHue, newSat, lightness)
                        focusManager.clearFocus()
                    }
                )

                Spacer(modifier = Modifier.height(14.dp))

                // 3. Lightness / Tone Slider
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicText(
                            text = "Tone Brightness",
                            style = TextStyle(color = colors.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        )
                        BasicText(
                            text = "${(lightness * 100).roundToInt()}%",
                            style = TextStyle(color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))

                    LightnessSlider(
                        hue = hue,
                        saturation = saturation,
                        lightness = lightness,
                        onLightnessChange = { newLightness ->
                            updateColorFromHsv(hue, saturation, newLightness)
                            focusManager.clearFocus()
                        }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 4. Curated Soft-Matte Swatches
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicText(
                        text = "Curated Soft-Matte Tones",
                        style = TextStyle(color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    M3_PRESET_SWATCHES.forEach { swatch ->
                        val swatchColor = runCatching {
                            Color(android.graphics.Color.parseColor(swatch.hex))
                        }.getOrDefault(defaultColor)

                        val isSelected = selectedHex.equals(swatch.hex, ignoreCase = true)

                        Box(
                            modifier = Modifier
                                .touchTarget(44.dp, 44.dp)
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(swatchColor)
                                .clickable {
                                    val parsedHsv = FloatArray(3)
                                    android.graphics.Color.colorToHSV(swatchColor.toArgb(), parsedHsv)
                                    hue = parsedHsv[0]
                                    saturation = parsedHsv[1]
                                    lightness = parsedHsv[2]
                                    selectedHex = swatch.hex
                                    customHexInput = swatch.hex
                                    focusManager.clearFocus()
                                }
                                .then(
                                    if (isSelected) {
                                        Modifier.border(2.5.dp, Color.White, RoundedCornerShape(10.dp))
                                    } else {
                                        Modifier.border(0.75.dp, Color.Black.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                BasicText(
                                    text = "✓",
                                    style = TextStyle(
                                        color = if (swatchColor.luminance() > 0.5f) Color.Black else Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 5. Retained Custom HEX Entry Box
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceContainerLow)
                        .border(1.dp, colors.outlineVariant, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(activeColor)
                            .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    BasicTextField(
                        value = customHexInput,
                        onValueChange = { input ->
                            val clean = input.trim().uppercase()
                            customHexInput = clean
                            if (clean.matches(Regex("^#[0-9A-F]{6}$"))) {
                                selectedHex = clean
                                runCatching {
                                    val parsedArgb = android.graphics.Color.parseColor(clean)
                                    val hsv = FloatArray(3)
                                    android.graphics.Color.colorToHSV(parsedArgb, hsv)
                                    hue = hsv[0]
                                    saturation = hsv[1]
                                    lightness = hsv[2]
                                }
                            } else if (clean.matches(Regex("^[0-9A-F]{6}$"))) {
                                val full = "#$clean"
                                selectedHex = full
                                runCatching {
                                    val parsedArgb = android.graphics.Color.parseColor(full)
                                    val hsv = FloatArray(3)
                                    android.graphics.Color.colorToHSV(parsedArgb, hsv)
                                    hue = hsv[0]
                                    saturation = hsv[1]
                                    lightness = hsv[2]
                                }
                            }
                        },
                        textStyle = TextStyle(
                            color = colors.text,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        singleLine = true,
                        cursorBrush = SolidColor(colors.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        modifier = Modifier.weight(1f),
                        decorationBox = { innerTextField ->
                            if (customHexInput.isEmpty()) {
                                BasicText(
                                    text = "e.g. #D4A373",
                                    style = TextStyle(color = colors.onSurfaceVariant.copy(alpha = 0.6f), fontSize = 14.sp)
                                )
                            }
                            innerTextField()
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 6. Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Reset to Default button
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            selectedHex = ""
                            customHexInput = ""
                            val defHsv = colorToHsv(defaultColor)
                            hue = defHsv[0]
                            saturation = defHsv[1]
                            lightness = defHsv[2]
                            focusManager.clearFocus()
                        }
                        .padding(vertical = 10.dp, horizontal = 10.dp)
                ) {
                    BasicText(
                        text = "Reset Default",
                        style = TextStyle(
                            color = colors.onSurfaceVariant,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Cancel
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onDismiss)
                            .padding(vertical = 10.dp, horizontal = 14.dp)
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

                    // Apply
                    val onAccentColor = if (colors.accent.luminance() > 0.55f) Color(0xFF0F172A) else Color.White
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(colors.accent)
                            .clickable {
                                onColorSelected(selectedHex)
                                onDismiss()
                            }
                            .padding(vertical = 10.dp, horizontal = 20.dp)
                    ) {
                        BasicText(
                            text = "Apply",
                            maxLines = 1,
                            style = TextStyle(
                                color = onAccentColor,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }
    }
}

/**
 * Interactive 2D Continuous HSV Color Wheel.
 * Drag anywhere on the disc to pick Hue (angle 0..360°) and Saturation (distance from center).
 */
@Composable
private fun InteractiveColorWheel(
    hue: Float,
    saturation: Float,
    lightness: Float,
    onHsvChange: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnHsvChange by rememberUpdatedState(onHsvChange)
    val sizeDp = 180.dp

    Box(
        modifier = modifier
            .size(sizeDp)
            .clip(CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    fun handleTouch(offset: Offset, sizePx: Float) {
                        val center = sizePx / 2f
                        val dx = offset.x - center
                        val dy = offset.y - center
                        val dist = sqrt(dx * dx + dy * dy)
                        val radius = center.coerceAtLeast(1f)
                        val sat = (dist / radius).coerceIn(0f, 1f)

                        val rad = atan2(dy, dx)
                        var deg = Math.toDegrees(rad.toDouble()).toFloat()
                        if (deg < 0f) deg += 360f

                        currentOnHsvChange(deg, sat)
                    }

                    detectTapGestures { offset ->
                        handleTouch(offset, size.width.toFloat())
                    }
                }
                .pointerInput(Unit) {
                    fun handleTouch(offset: Offset, sizePx: Float) {
                        val center = sizePx / 2f
                        val dx = offset.x - center
                        val dy = offset.y - center
                        val dist = sqrt(dx * dx + dy * dy)
                        val radius = center.coerceAtLeast(1f)
                        val sat = (dist / radius).coerceIn(0f, 1f)

                        val rad = atan2(dy, dx)
                        var deg = Math.toDegrees(rad.toDouble()).toFloat()
                        if (deg < 0f) deg += 360f

                        currentOnHsvChange(deg, sat)
                    }

                    detectDragGestures { change, _ ->
                        change.consume()
                        handleTouch(change.position, size.width.toFloat())
                    }
                }
        ) {
            val radius = size.width / 2f

            // 1. Continuous 360° Hue Sweep Gradient
            val sweepBrush = Brush.sweepGradient(
                colors = listOf(
                    Color.Red,
                    Color.Yellow,
                    Color.Green,
                    Color.Cyan,
                    Color.Blue,
                    Color.Magenta,
                    Color.Red
                ),
                center = center
            )
            drawCircle(brush = sweepBrush, radius = radius, center = center)

            // 2. Radial Saturation Falloff (White center to transparent edge)
            val saturationBrush = Brush.radialGradient(
                colors = listOf(Color.White, Color.Transparent),
                center = center,
                radius = radius
            )
            drawCircle(brush = saturationBrush, radius = radius, center = center)

            // 3. Lightness Scrim (if lightness < 1.0f)
            if (lightness < 1f) {
                drawCircle(
                    color = Color.Black.copy(alpha = 1f - lightness),
                    radius = radius,
                    center = center
                )
            }

            // 4. Outer Subtle Border
            drawCircle(
                color = Color.White.copy(alpha = 0.25f),
                radius = radius,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )

            // 5. Active Selector Knob Position
            val rad = Math.toRadians(hue.toDouble())
            val knobDist = saturation * radius
            val knobX = center.x + (knobDist * cos(rad)).toFloat()
            val knobY = center.y + (knobDist * sin(rad)).toFloat()
            val knobCenter = Offset(knobX, knobY)

            // Outer white ring
            drawCircle(
                color = Color.White,
                radius = 11.dp.toPx(),
                center = knobCenter,
                style = Stroke(width = 2.5.dp.toPx())
            )
            // Inner dark contrast ring
            drawCircle(
                color = Color.Black.copy(alpha = 0.5f),
                radius = 12.5.dp.toPx(),
                center = knobCenter,
                style = Stroke(width = 1.dp.toPx())
            )
            // Center active color dot
            drawCircle(
                color = Color.hsv(hue, saturation, lightness),
                radius = 8.5.dp.toPx(),
                center = knobCenter
            )
        }
    }
}

/**
 * Horizontal Lightness / Value Slider.
 * Allows adjusting the tone brightness from deep dark to vivid pastel.
 */
@Composable
private fun LightnessSlider(
    hue: Float,
    saturation: Float,
    lightness: Float,
    onLightnessChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnLightnessChange by rememberUpdatedState(onLightnessChange)
    val barHeight = 22.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(barHeight)
            .clip(RoundedCornerShape(11.dp))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.toFloat()).coerceIn(0.15f, 1f)
                    currentOnLightnessChange(frac)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val frac = (change.position.x / size.width.toFloat()).coerceIn(0.15f, 1f)
                    currentOnLightnessChange(frac)
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val gradient = Brush.horizontalGradient(
                colors = listOf(
                    Color.Black,
                    Color.hsv(hue, saturation, 0.5f),
                    Color.hsv(hue, saturation, 1f)
                )
            )
            drawRoundRect(
                brush = gradient,
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.20f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f),
                style = Stroke(width = 1.dp.toPx())
            )

            // Draggable Knob
            val knobX = (lightness * size.width).coerceIn(11.dp.toPx(), size.width - 11.dp.toPx())
            drawCircle(
                color = Color.White,
                radius = 9.dp.toPx(),
                center = Offset(knobX, size.height / 2f)
            )
            drawCircle(
                color = Color.Black.copy(alpha = 0.4f),
                radius = 9.5.dp.toPx(),
                center = Offset(knobX, size.height / 2f),
                style = Stroke(width = 1.5.dp.toPx())
            )
            drawCircle(
                color = Color.hsv(hue, saturation, lightness),
                radius = 6.5.dp.toPx(),
                center = Offset(knobX, size.height / 2f)
            )
        }
    }
}

/** Extension to estimate perceptual luminance for contrast checks. */
private fun Color.luminance(): Float {
    return (0.299f * red + 0.587f * green + 0.114f * blue)
}
