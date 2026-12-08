package com.freedom.player.feature.player

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.network.fcast.*
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.*


@Composable
internal fun InfoCard(title: String, items: List<Pair<String, String>>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
            .padding(12.dp)
    ) {
        BasicText(title, style = TextStyle(color = Color(0xFF94A3B8), fontSize = 11.sp, fontWeight = FontWeight.Bold))
        Spacer(Modifier.height(8.dp))
        items.forEach { (label, value) ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                BasicText(label, style = TextStyle(color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp))
                BasicText(value, style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}


@Composable
internal fun MenuSectionTitle(title: String) {
    BasicText(
        text = title,
        style = TextStyle(color = Color(0xFF64748B), fontSize = 11.sp, fontWeight = FontWeight.Bold),
        modifier = Modifier.padding(top = 10.dp, bottom = 6.dp)
    )
}


@Composable
internal fun MenuOptionRow(
    icon: @Composable () -> Unit,
    title: String,
    badge: String? = null,
    hasArrow: Boolean = true,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(vertical = 9.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Squircle Icon Container
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            icon()
        }

        Spacer(Modifier.width(12.dp))

        BasicText(
            text = title,
            style = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium),
            modifier = Modifier.weight(1f)
        )
        if (badge != null) {
            BasicText(
                text = badge,
                style = TextStyle(color = Color(0xFF94A3B8), fontSize = 12.5.sp)
            )
        }
        if (hasArrow) {
            Spacer(Modifier.width(6.dp))
            BasicText("›", style = TextStyle(color = Color.Gray, fontSize = 17.sp, fontWeight = FontWeight.Bold))
        }
    }
}


@Composable
internal fun MenuSwitchRow(
    title: String,
    subtitle: String? = null,
    icon: (@Composable () -> Unit)? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalFreedomColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                icon()
            }
            Spacer(Modifier.width(12.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            BasicText(title, style = TextStyle(color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Medium))
            if (subtitle != null) {
                BasicText(subtitle, style = TextStyle(color = Color(0xFF94A3B8), fontSize = 11.sp))
            }
        }

        // Custom iOS/Obsidian style toggle pill
        Box(
            modifier = Modifier
                .size(width = 42.dp, height = 24.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (checked) colors.accent else Color.White.copy(alpha = 0.15f))
                .padding(2.dp),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (checked) Color.Black else Color.White)
            )
        }
    }
}


@Composable
internal fun MenuRadioRow(
    label: String,
    subtitle: String? = null,
    selected: Boolean,
    onSelect: () -> Unit
) {
    val colors = LocalFreedomColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onSelect() }
            .padding(vertical = 9.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            BasicText(
                label,
                style = TextStyle(
                    color = if (selected) colors.accent else Color.White,
                    fontSize = 13.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                )
            )
            if (subtitle != null) {
                BasicText(subtitle, style = TextStyle(color = Color.Gray, fontSize = 11.5.sp))
            }
        }

        // Radio circle indicator
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .border(1.5.dp, if (selected) colors.accent else Color.Gray, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(colors.accent)
                )
            }
        }
    }
}


/**
 * Robust Directional Slider with Horizontal-Only drag detection and Tap Steppers.
 */
@Composable
internal fun MenuSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onStep: ((Int) -> Unit)? = null,
    onReset: (() -> Unit)? = null
) {
    val colors = LocalFreedomColors.current
    val currentOnValueChange by rememberUpdatedState(onValueChange)

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(label, style = TextStyle(color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Medium))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (onStep != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .clickable { onStep(-1) }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        BasicText("–", style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                    }
                }

                BasicText(
                    valueText,
                    style = TextStyle(color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                    modifier = Modifier.widthIn(min = 36.dp)
                )

                if (onStep != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .clickable { onStep(1) }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        BasicText("+", style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                    }
                }

                if (onReset != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { onReset() }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        BasicText("↺", style = TextStyle(color = Color.Gray, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Horizontal-only drag slider track with touch slop (never intercepts vertical list scroll)
        val fraction = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .pointerInput(valueRange) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val newFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        val newValue = valueRange.start + newFraction * (valueRange.endInclusive - valueRange.start)
                        currentOnValueChange(newValue)
                    }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            // Track background
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.15f))
            )
            // Active filled track
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(colors.accent)
            )
            // Handle thumb
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .wrapContentWidth(Alignment.End)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(1.5.dp, colors.accent, CircleShape)
            )
        }
    }
}

