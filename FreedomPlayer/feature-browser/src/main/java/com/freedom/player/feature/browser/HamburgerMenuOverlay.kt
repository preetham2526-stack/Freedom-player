package com.freedom.player.feature.browser

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.ui.LocalFreedomColors

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun HamburgerMenuOverlay(
    visible: Boolean,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenThemePicker: () -> Unit = {},
    onOpenEqualizer: () -> Unit = {},
    onOpenNetworkStream: () -> Unit = {},
    onOpenHelp: () -> Unit = {},
    onOpenFCast: () -> Unit = {},
    privacyModeEnabled: Boolean = false,
    onTogglePrivacy: (Boolean) -> Unit = {}
) {
    val colors = LocalFreedomColors.current
    val context = LocalContext.current
    val versionName = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "1.0-dev120"
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(260)),
        exit = fadeOut(animationSpec = tween(220))
    ) {
        // Full screen overlay consuming all pointer events to eliminate any background screen flicker
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.62f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    onDismiss()
                }
                .pointerInput(Unit) {
                    var totalDragX = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { totalDragX = 0f },
                        onHorizontalDrag = { _, dragAmount ->
                            totalDragX += dragAmount
                            if (totalDragX < -30f) {
                                onDismiss()
                            }
                        }
                    )
                }
        ) {
            // Side Drawer Panel — animated slide in / out
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(300.dp)
                    .animateEnterExit(
                        enter = slideInHorizontally(
                            initialOffsetX = { -it },
                            animationSpec = tween(280, easing = FastOutSlowInEasing)
                        ),
                        exit = slideOutHorizontally(
                            targetOffsetX = { -it },
                            animationSpec = tween(240, easing = FastOutSlowInEasing)
                        )
                    )
                    .clip(RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp))
                    .background(colors.surfaceContainer)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        // consume clicks so clicking inside drawer does not dismiss scrim
                    }
                    .pointerInput(Unit) {
                        var totalDragX = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { totalDragX = 0f },
                            onHorizontalDrag = { _, dragAmount ->
                                totalDragX += dragAmount
                                // Swiping left inside drawer closes the menu
                                if (totalDragX < -30f) {
                                    onDismiss()
                                }
                            }
                        )
                    }
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                // App Brand Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(22.dp)) {
                            val w = size.width
                            val h = size.height
                            val path = androidx.compose.ui.graphics.Path().apply {
                                moveTo(w * 0.22f, h * 0.15f)
                                lineTo(w * 0.85f, h * 0.5f)
                                lineTo(w * 0.22f, h * 0.85f)
                                close()
                            }
                            drawPath(path, colors.accent)
                        }
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column {
                        BasicText(
                            text = "Freedom Player",
                            style = TextStyle(
                                color = colors.text,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        BasicText(
                            text = "v$versionName",
                            style = TextStyle(
                                color = colors.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal
                            )
                        )
                    }
                }

                // Divider
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.outlineVariant.copy(alpha = 0.45f))
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Card Interface Menu Items
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // App Theme Card
                    MenuCardItem(
                        title = "App Theme",
                        subtitle = "Select palette & style",
                        iconType = MenuIconType.Theme,
                        onClick = {
                            onDismiss()
                            onOpenThemePicker()
                        }
                    )

                    // Equalizer Card
                    MenuCardItem(
                        title = "Equalizer",
                        subtitle = "Sound presets & tuning",
                        iconType = MenuIconType.Equalizer,
                        onClick = {
                            onDismiss()
                            onOpenEqualizer()
                        }
                    )

                    // Local Network Card
                    MenuCardItem(
                        title = "Local Network",
                        subtitle = if (privacyModeEnabled) "Disabled in Privacy Mode 🔒" else "Play network stream & URLs",
                        iconType = MenuIconType.Network,
                        enabled = !privacyModeEnabled,
                        trailingBadge = if (privacyModeEnabled) "🔒" else null,
                        onDisabledClick = {
                            android.widget.Toast.makeText(context, "Local Network is disabled while Privacy Mode is active.", android.widget.Toast.LENGTH_SHORT).show()
                        },
                        onClick = {
                            onDismiss()
                            onOpenNetworkStream()
                        }
                    )

                    // Player Setting Card
                    MenuCardItem(
                        title = "Player Setting",
                        subtitle = "Gestures, playback, controls",
                        iconType = MenuIconType.Settings,
                        onClick = {
                            onDismiss()
                            onOpenSettings()
                        }
                    )

                    // Help Document Card
                    MenuCardItem(
                        title = "Help Document",
                        subtitle = "Gestures & player guide",
                        iconType = MenuIconType.Help,
                        onClick = {
                            onDismiss()
                            onOpenHelp()
                        }
                    )

                    // FCast Receiver Card
                    MenuCardItem(
                        title = "FCast",
                        subtitle = if (privacyModeEnabled) "Disabled in Privacy Mode 🔒" else "Wireless media streaming",
                        iconType = MenuIconType.FCast,
                        enabled = !privacyModeEnabled,
                        trailingBadge = if (privacyModeEnabled) "🔒" else null,
                        onDisabledClick = {
                            android.widget.Toast.makeText(context, "FCast is disabled while Privacy Mode is active.", android.widget.Toast.LENGTH_SHORT).show()
                        },
                        onClick = {
                            onDismiss()
                            onOpenFCast()
                        }
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Privacy / Local Mode Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (privacyModeEnabled) colors.accent.copy(alpha = 0.14f) else colors.surfaceContainerHigh)
                        .border(
                            width = 1.dp,
                            color = if (privacyModeEnabled) colors.accent.copy(alpha = 0.45f) else colors.outlineVariant,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onTogglePrivacy(!privacyModeEnabled) }
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            BasicText(
                                text = "Privacy / Local Mode",
                                style = TextStyle(
                                    color = if (privacyModeEnabled) colors.accent else colors.text,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            BasicText(
                                text = if (privacyModeEnabled) "Active: 100% Offline (Zero Traffic)" else "Offline & strict privacy",
                                style = TextStyle(
                                    color = colors.textSecondary,
                                    fontSize = 11.5.sp
                                )
                            )
                        }

                        // Toggle switch
                        Box(
                            modifier = Modifier
                                .size(width = 38.dp, height = 22.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (privacyModeEnabled) colors.accent else Color.DarkGray.copy(alpha = 0.6f))
                                .padding(2.5.dp),
                            contentAlignment = if (privacyModeEnabled) Alignment.CenterEnd else Alignment.CenterStart
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(17.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
}

private enum class MenuIconType {
    Theme, Equalizer, Network, Settings, Help, FCast
}

@Composable
private fun MenuCardItem(
    title: String,
    subtitle: String,
    iconType: MenuIconType,
    enabled: Boolean = true,
    trailingBadge: String? = null,
    onDisabledClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val colors = LocalFreedomColors.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surfaceContainerHigh)
            .then(if (!enabled) Modifier.alpha(0.38f) else Modifier)
            .clickable {
                if (enabled) {
                    onClick()
                } else {
                    onDisabledClick?.invoke()
                }
            }
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon container
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                MenuIconRenderer(type = iconType, color = colors.accent)
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Label & Subtitle
            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = title,
                    style = TextStyle(
                        color = colors.text,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
                Spacer(modifier = Modifier.height(2.dp))
                BasicText(
                    text = subtitle,
                    style = TextStyle(
                        color = colors.textSecondary,
                        fontSize = 11.sp
                    )
                )
            }

            // Trailing Chevron or Lock Badge
            if (trailingBadge != null) {
                BasicText(
                    text = trailingBadge,
                    style = TextStyle(color = colors.textSecondary, fontSize = 12.sp)
                )
            } else {
                Canvas(modifier = Modifier.size(12.dp)) {
                    val w = size.width
                    val h = size.height
                    val stroke = 1.8f.dp.toPx()
                    drawLine(
                        color = colors.textSecondary.copy(alpha = 0.6f),
                        start = Offset(w * 0.3f, h * 0.15f),
                        end = Offset(w * 0.75f, h * 0.5f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = colors.textSecondary.copy(alpha = 0.6f),
                        start = Offset(w * 0.75f, h * 0.5f),
                        end = Offset(w * 0.3f, h * 0.85f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuIconRenderer(type: MenuIconType, color: Color) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 1.6f.dp.toPx()

        when (type) {
            MenuIconType.Theme -> {
                drawCircle(color = color, radius = w * 0.42f, center = center, style = Stroke(width = stroke))
                drawCircle(color = color, radius = w * 0.1f, center = Offset(w * 0.35f, h * 0.4f))
                drawCircle(color = color, radius = w * 0.1f, center = Offset(w * 0.65f, h * 0.4f))
                drawCircle(color = color, radius = w * 0.1f, center = Offset(w * 0.5f, h * 0.68f))
            }
            MenuIconType.Equalizer -> {
                drawLine(color, Offset(w * 0.2f, h * 0.15f), Offset(w * 0.2f, h * 0.85f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawCircle(color, radius = 2.dp.toPx(), center = Offset(w * 0.2f, h * 0.4f))

                drawLine(color, Offset(w * 0.5f, h * 0.15f), Offset(w * 0.5f, h * 0.85f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawCircle(color, radius = 2.dp.toPx(), center = Offset(w * 0.5f, h * 0.65f))

                drawLine(color, Offset(w * 0.8f, h * 0.15f), Offset(w * 0.8f, h * 0.85f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawCircle(color, radius = 2.dp.toPx(), center = Offset(w * 0.8f, h * 0.3f))
            }
            MenuIconType.Network -> {
                drawCircle(color, radius = 2f.dp.toPx(), center = Offset(w * 0.5f, h * 0.8f))
                drawArc(
                    color = color,
                    startAngle = 210f,
                    sweepAngle = 120f,
                    useCenter = false,
                    topLeft = Offset(w * 0.25f, h * 0.4f),
                    size = Size(w * 0.5f, h * 0.5f),
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                drawArc(
                    color = color,
                    startAngle = 210f,
                    sweepAngle = 120f,
                    useCenter = false,
                    topLeft = Offset(w * 0.05f, h * 0.18f),
                    size = Size(w * 0.9f, h * 0.9f),
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            MenuIconType.Settings -> {
                drawLine(color, Offset(w * 0.1f, h * 0.35f), Offset(w * 0.9f, h * 0.35f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawCircle(color, radius = 2.5f.dp.toPx(), center = Offset(w * 0.35f, h * 0.35f))

                drawLine(color, Offset(w * 0.1f, h * 0.68f), Offset(w * 0.9f, h * 0.68f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawCircle(color, radius = 2.5f.dp.toPx(), center = Offset(w * 0.68f, h * 0.68f))
            }
            MenuIconType.Help -> {
                drawCircle(color, radius = w * 0.44f, center = center, style = Stroke(width = stroke))
                drawLine(color, Offset(w * 0.5f, h * 0.28f), Offset(w * 0.5f, h * 0.48f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawCircle(color, radius = 1.5f.dp.toPx(), center = Offset(w * 0.5f, h * 0.68f))
            }
            MenuIconType.FCast -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.1f, h * 0.15f),
                    size = Size(w * 0.8f, h * 0.62f),
                    cornerRadius = CornerRadius(3f.dp.toPx()),
                    style = Stroke(width = stroke)
                )
                drawArc(
                    color = color,
                    startAngle = 270f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(w * 0.1f, h * 0.45f),
                    size = Size(w * 0.4f, h * 0.4f),
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
    }
}
