package com.freedom.player.core.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.OneUiTheme
import kotlinx.coroutines.delay

/**
 * One UI Rounded Island Card container.
 * Encapsulates related setting items into a cohesive, borderless island with 26dp rounded corners.
 */
@Composable
fun OneUiIslandCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(OneUiTheme.CardIsland)
            .padding(vertical = 4.dp),
        content = content
    )
}

/**
 * Standard One UI Preference Row.
 * Supports:
 * - 36dp squircle with monochrome glyph
 * - Single-line defensive text bounds (no text wrapping or sibling crushing)
 * - Trailing slot for switches, segmented pills, value capsules, or chevrons
 * - Deep-link center-scroll bringing into view and double-blink pulse highlight
 */
/**
 * Precise matching helper to ensure search result IDs link deterministically to setting rows.
 * Uses exact ID match or strict title normalization — never loose multi-word tokens.
 */
fun isSettingMatch(targetId: String?, settingId: String?, title: String): Boolean {
    if (targetId.isNullOrBlank()) return false
    // 1. Direct ID match (highest priority, 100% deterministic)
    if (settingId != null && settingId.equals(targetId, ignoreCase = true)) return true

    // 2. Exact normalized title match if settingId was not provided on the row
    val cleanTitle = title.lowercase().replace(Regex("[^a-z0-9]"), "_").trim('_')
    if (cleanTitle == targetId.lowercase()) return true
    if (cleanTitle.replace("_", "") == targetId.lowercase().replace("_", "")) return true

    return false
}

/**
 * Standard One UI Preference Row.
 * Supports:
 * - 36dp squircle with monochrome glyph
 * - Single-line defensive text bounds (no text wrapping or sibling crushing)
 * - Trailing slot for switches, segmented pills, value capsules, or chevrons
 * - Deep-link center-scroll bringing into view and double-blink pulse highlight
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun OneUiPreferenceRow(
    title: String,
    description: String = "",
    iconRes: Int? = null,
    enabled: Boolean = true,
    isHighlighted: Boolean = false,
    settingId: String? = null,
    showChevron: Boolean = false,
    modifier: Modifier = Modifier,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val targetSettingId = LocalHighlightedSettingId.current
    val isTarget = isSettingMatch(targetSettingId, settingId, title) || isHighlighted

    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val highlightAnim = remember { Animatable(0f) }

    LaunchedEffect(isTarget) {
        if (isTarget) {
            delay(240L)
            try {
                bringIntoViewRequester.bringIntoView()
            } catch (e: Exception) {
                // Ignore if container not yet laid out
            }
            delay(80L)
            // Authentic One UI double accent pulse: 0 -> 1 -> 0 -> 1 -> 0
            highlightAnim.snapTo(0f)
            highlightAnim.animateTo(1f, tween(260, easing = FastOutSlowInEasing))
            highlightAnim.animateTo(0f, tween(260, easing = FastOutSlowInEasing))
            highlightAnim.animateTo(1f, tween(260, easing = FastOutSlowInEasing))
            highlightAnim.animateTo(0f, tween(320, easing = FastOutSlowInEasing))
        } else {
            highlightAnim.snapTo(0f)
        }
    }

    val colors = LocalFreedomColors.current
    val rowModifier = modifier
        .fillMaxWidth()
        .bringIntoViewRequester(bringIntoViewRequester)
        .alpha(if (enabled) 1f else 0.42f)
        .then(
            if (highlightAnim.value > 0.01f) {
                Modifier
                    .background(colors.accent.copy(alpha = highlightAnim.value * 0.24f), RoundedCornerShape(14.dp))
                    .border((1.2 * highlightAnim.value).dp, colors.accent.copy(alpha = highlightAnim.value * 0.85f), RoundedCornerShape(14.dp))
            } else Modifier
        )
        .then(
            if (onClick != null && enabled) {
                Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onClick() }
            } else Modifier
        )
        .padding(horizontal = 20.dp, vertical = 14.dp)

    Row(
        modifier = rowModifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Leading Monochrome Icon Squircle
        if (iconRes != null) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(OneUiTheme.IconSquircle),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(OneUiTheme.IconGlyph),
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
        }

        // Bounded Title + Subtitle Column
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .padding(end = 8.dp)
        ) {
            BasicText(
                text = title,
                style = TextStyle(
                    color = OneUiTheme.TextPrimary,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.1).sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (description.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                BasicText(
                    text = description,
                    style = TextStyle(
                        color = OneUiTheme.TextSecondary,
                        fontSize = 13.sp,
                        lineHeight = 17.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Trailing Content Slot (Right-aligned)
        if (trailingContent != null) {
            Box(
                contentAlignment = Alignment.CenterEnd
            ) {
                trailingContent()
            }
        } else if (showChevron && onClick != null) {
            BasicText(
                text = "›",
                style = TextStyle(
                    color = OneUiTheme.Chevron,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Light
                )
            )
        }
    }
}

/**
 * Indented hairline divider matching Samsung One UI.
 * Skips the leading icon column so the separator lines up with the text label.
 */
@Composable
fun OneUiDivider(
    modifier: Modifier = Modifier,
    hasLeadingIcon: Boolean = true
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = if (hasLeadingIcon) 66.dp else 16.dp, end = 16.dp)
            .height(0.6.dp)
            .background(OneUiTheme.Divider)
    )
}

/**
 * Authentic Samsung One UI Animated Toggle Switch.
 * Smooth 46x26dp pill with an animated sliding white knob and responsive spring physics.
 */
@Composable
fun OneUiSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) OneUiTheme.SwitchOnTrack else OneUiTheme.SwitchOffTrack,
        animationSpec = tween(180),
        label = "OneUiSwitchTrack"
    )

    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 21.dp else 3.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "OneUiSwitchThumb"
    )

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .size(width = 46.dp, height = 26.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(RoundedCornerShape(13.dp))
            .background(trackColor)
            .then(
                if (enabled && onCheckedChange != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null
                    ) {
                        onCheckedChange(!checked)
                    }
                } else Modifier
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(20.dp)
                .clip(CircleShape)
                .background(OneUiTheme.SwitchThumb)
        )
    }
}

/**
 * Inline One UI Segmented Control for 2 to 3 discrete options (e.g. [ List | Grid ]).
 * Prevents unnecessary modal dialog popups for compact multi-choice selections.
 */
@Composable
fun OneUiSegmentedPill(
    options: List<String>,
    selectedIndex: Int,
    onOptionSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalFreedomColors.current
    Row(
        modifier = modifier
            .height(32.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { index, title ->
            val isSelected = index == selectedIndex
            val itemBackground by animateColorAsState(
                targetValue = if (isSelected) colors.accent else Color.Transparent,
                animationSpec = tween(160),
                label = "SegmentedPillBg"
            )

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(itemBackground)
                    .clickable { onOptionSelected(index) }
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    text = title,
                    style = TextStyle(
                        color = if (isSelected) Color.White else colors.textSecondary,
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

/**
 * Two-tier Value Row matching Samsung One UI (e.g. "Screen mode" with "Vivid" beneath).
 */
@Composable
fun OneUiValueRow(
    title: String,
    value: String,
    iconRes: Int? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    OneUiPreferenceRow(
        title = title,
        description = value,
        iconRes = iconRes,
        onClick = onClick,
        modifier = modifier
    )
}

/**
 * Section Header Caption displayed above each One UI Island Card.
 */
@Composable
fun OneUiSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    BasicText(
        text = title,
        style = TextStyle(
            color = OneUiTheme.TextSecondary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp)
    )
}
