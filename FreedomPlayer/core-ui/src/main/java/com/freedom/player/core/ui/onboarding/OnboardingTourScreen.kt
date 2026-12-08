package com.freedom.player.core.ui.onboarding

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.data.StudioTemplates
import com.freedom.player.core.ui.components.MorpheSwitch

// Option A — Editorial Clover (Material 3 Expressive) exact palette tokens
private object M3EPlumTokens {
    val BgBase = Color(0xFF141218)
    val TextPrimary = Color(0xFFE6E0E9)
    val Accent = Color(0xFFD0BCFF)
    val OnAccent = Color(0xFF381E72)
    val Surface = Color(0xFF211F26)
    val SurfaceHigh = Color(0xFF2B2930)
    val Muted = Color(0xFFCAC4D0)
    val GrantedBg = Color(0x3310B981)
    val GrantedFg = Color(0xFF10B981)
}

private data class ThemeChoice(
    val key: String,
    val label: String,
    val swatch: Color
)

private val ONBOARDING_THEMES = listOf(
    ThemeChoice("dark", "Cinema Dark", Color(0xFF141820)),
    ThemeChoice("oled", "OLED Black", Color(0xFF000000)),
    ThemeChoice("charcoal", "Charcoal", Color(0xFF1E2229)),
    ThemeChoice("warm", "Warm Sepia", Color(0xFF2E241C)),
    ThemeChoice("fossify", "Fossify Slate", Color(0xFF1E2E3A)),
    ThemeChoice("plum", "Editorial Plum", Color(0xFF1E1626)),
    ThemeChoice("sapphire", "Midnight Sapphire", Color(0xFF0E1D30)),
    ThemeChoice("emerald", "Emerald Forest", Color(0xFF11221B)),
    ThemeChoice("crimson", "Crimson Velvet", Color(0xFF231217)),
    ThemeChoice("light", "Clean Light", Color(0xFFF5F6F8))
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingTourScreen(
    appSettings: AppSettings,
    hasMediaPermission: Boolean,
    onRequestMediaPermission: () -> Unit,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    isReplay: Boolean = false,
    onCompleteTour: (selectedTheme: String, privacyMode: Boolean, selectedPresetName: String) -> Unit,
    onSkipTour: () -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    var selectedTheme by remember {
        mutableStateOf(
            appSettings.appTheme.ifBlank { "dark" }.let { if (it.equals("sepia", ignoreCase = true)) "warm" else it }
        )
    }
    var privacyMode by remember { mutableStateOf(appSettings.privacyMode) }
    var selectedPresetName by remember {
        mutableStateOf(
            appSettings.activePresetName?.takeIf {
                it in StudioTemplates.FACTORY_PRESET_NAMES && it != StudioTemplates.PRESET_BLANK
            } ?: StudioTemplates.DEFAULT_PRESET_NAME
        )
    }

    BackHandler {
        if (step > 0) {
            step -= 1
        } else if (isReplay) {
            onSkipTour()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(M3EPlumTokens.BgBase)
    ) {
        // Ambient radial plum-violet glow matching CSS radial-gradient(circle at 50% 14%, rgba(208,188,255,0.18), transparent 54%)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.14f)
            val radius = size.maxDimension * 0.54f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(M3EPlumTokens.Accent.copy(alpha = 0.18f), Color.Transparent),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            // Top Bar: Expressive Spring Step Dots + Skip Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(4) { idx ->
                        val active = idx == step
                        val done = idx < step
                        val dotWidth by animateDpAsState(
                            targetValue = when {
                                active -> 30.dp
                                done -> 10.dp
                                else -> 7.dp
                            },
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "dot_width_$idx"
                        )
                        Box(
                            modifier = Modifier
                                .width(dotWidth)
                                .height(7.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        active -> M3EPlumTokens.Accent
                                        done -> M3EPlumTokens.Accent.copy(alpha = 0.6f)
                                        else -> M3EPlumTokens.Muted.copy(alpha = 0.35f)
                                    }
                                )
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(M3EPlumTokens.Surface)
                        .clickable { onSkipTour() }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    BasicText(
                        text = if (isReplay) "Close" else "Skip",
                        style = TextStyle(
                            color = M3EPlumTokens.Muted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Animated Step Stage
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val forward = targetState >= initialState
                        (slideInHorizontally(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) { width -> if (forward) width / 4 else -width / 4 } + fadeIn())
                            .togetherWith(
                                slideOutHorizontally { width -> if (forward) -width / 6 else width / 6 } + fadeOut()
                            )
                    },
                    label = "m3e_step_stage"
                ) { currentStep ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (currentStep) {
                            0 -> StepWelcome()
                            1 -> StepAccessPrivacyTheme(
                                hasMediaPermission = hasMediaPermission,
                                onRequestMediaPermission = onRequestMediaPermission,
                                hasNotificationPermission = hasNotificationPermission,
                                onRequestNotificationPermission = onRequestNotificationPermission,
                                privacyMode = privacyMode,
                                onTogglePrivacy = { privacyMode = it },
                                selectedTheme = selectedTheme,
                                onSelectTheme = { selectedTheme = it }
                            )
                            2 -> StepPresetPicker(
                                selectedPresetName = selectedPresetName,
                                onSelectPreset = { selectedPresetName = it }
                            )
                            else -> StepPowerTips()
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Expressive Bottom Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step > 0) {
                    Box(
                        modifier = Modifier
                            .height(54.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(M3EPlumTokens.Surface)
                            .clickable { step -= 1 }
                            .padding(horizontal = 22.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            text = "Back",
                            style = TextStyle(
                                color = M3EPlumTokens.TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(CircleShape)
                        .background(M3EPlumTokens.Accent)
                        .clickable {
                            if (step < 3) {
                                step += 1
                            } else {
                                onCompleteTour(selectedTheme, privacyMode, selectedPresetName)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = if (step < 3) "Continue" else "Start Watching",
                        style = TextStyle(
                            color = M3EPlumTokens.OnAccent,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpressiveHeroShape(step: Int) {
    var popped by remember(step) { mutableStateOf(false) }
    LaunchedEffect(step) { popped = true }

    val scaleAnim by animateFloatAsState(
        targetValue = if (popped) 1f else 0.7f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "hero_scale"
    )
    val rotAnim by animateFloatAsState(
        targetValue = if (popped) 0f else -8f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "hero_rot"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(124.dp)
                .graphicsLayer {
                    scaleX = scaleAnim
                    scaleY = scaleAnim
                    rotationZ = rotAnim
                }
        ) {
            val s = size.minDimension / 120f
            scale(scaleX = s, scaleY = s, pivot = Offset.Zero) {
                when (step) {
                    0 -> {
                        // 4-Leaf Clover + Play Triangle
                        val clover = Path().apply {
                            moveTo(60f, 8f)
                            cubicTo(78f, 8f, 86f, 24f, 86f, 34f)
                            cubicTo(96f, 34f, 112f, 42f, 112f, 60f)
                            cubicTo(112f, 78f, 96f, 86f, 86f, 86f)
                            cubicTo(86f, 96f, 78f, 112f, 60f, 112f)
                            cubicTo(42f, 112f, 34f, 96f, 34f, 86f)
                            cubicTo(24f, 86f, 8f, 78f, 8f, 60f)
                            cubicTo(8f, 42f, 24f, 34f, 34f, 34f)
                            cubicTo(34f, 24f, 42f, 8f, 60f, 8f)
                            close()
                        }
                        drawPath(clover, color = M3EPlumTokens.Accent.copy(alpha = 0.22f))
                        val play = Path().apply {
                            moveTo(48f, 44f)
                            lineTo(78f, 60f)
                            lineTo(48f, 76f)
                            close()
                        }
                        drawPath(play, color = M3EPlumTokens.Accent)
                    }
                    1 -> {
                        // Super-rounded Squircle + User/Privacy Glyph
                        drawRoundRect(
                            color = M3EPlumTokens.Accent.copy(alpha = 0.22f),
                            topLeft = Offset(14f, 14f),
                            size = Size(92f, 92f),
                            cornerRadius = CornerRadius(34f, 34f)
                        )
                        drawCircle(
                            color = M3EPlumTokens.Accent,
                            radius = 14f,
                            center = Offset(60f, 52f),
                            style = Stroke(width = 6f)
                        )
                        val shoulders = Path().apply {
                            moveTo(36f, 88f)
                            cubicTo(36f, 74f, 84f, 74f, 84f, 88f)
                        }
                        drawPath(
                            shoulders,
                            color = M3EPlumTokens.Accent,
                            style = Stroke(width = 6f, cap = StrokeCap.Round)
                        )
                    }
                    2 -> {
                        // Starburst Polygon + Player Frame
                        val star = Path().apply {
                            val pts = listOf(
                                60f to 8f, 75f to 32f, 104f to 30f, 92f to 56f,
                                110f to 80f, 82f to 88f, 76f to 114f, 52f to 98f,
                                26f to 108f, 30f to 80f, 10f to 62f, 34f to 44f,
                                32f to 16f, 54f to 28f
                            )
                            moveTo(pts.first().first, pts.first().second)
                            pts.drop(1).forEach { (x, y) -> lineTo(x, y) }
                            close()
                        }
                        drawPath(star, color = M3EPlumTokens.Accent.copy(alpha = 0.24f))
                        drawRoundRect(
                            color = M3EPlumTokens.Accent,
                            topLeft = Offset(38f, 42f),
                            size = Size(44f, 36f),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                    }
                    else -> {
                        // Circle + Checkmark
                        drawCircle(
                            color = M3EPlumTokens.Accent.copy(alpha = 0.22f),
                            radius = 48f,
                            center = Offset(60f, 60f)
                        )
                        val check = Path().apply {
                            moveTo(40f, 62f)
                            lineTo(54f, 76f)
                            lineTo(82f, 46f)
                        }
                        drawPath(
                            check,
                            color = M3EPlumTokens.Accent,
                            style = Stroke(width = 8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepWelcome() {
    ExpressiveHeroShape(step = 0)
    BasicText(
        text = "Meet\nFreedomPlayer.",
        style = TextStyle(
            color = M3EPlumTokens.TextPrimary,
            fontSize = 29.sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 32.sp,
            letterSpacing = (-0.7).sp
        )
    )
    BasicText(
        text = "A player engineered so you control every pixel, gesture, and playback detail.",
        style = TextStyle(color = M3EPlumTokens.Muted, fontSize = 13.5.sp, lineHeight = 19.sp)
    )
    M3ETonalFeatureCard(
        badge = "Layout Studio",
        title = "Reshape Every Control",
        body = "Drag zones, morph pills, and tune scrims in real time."
    )
    M3ETonalFeatureCard(
        badge = "4-State Player",
        title = "Portrait, Split, Landscape & Mini",
        body = "Fluid physics across every orientation."
    )
    M3ETonalFeatureCard(
        badge = "MPV Core",
        title = "Zero Telemetry. Pure Playback.",
        body = "Hardware decoding, HDR, and offline-first privacy."
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepAccessPrivacyTheme(
    hasMediaPermission: Boolean,
    onRequestMediaPermission: () -> Unit,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    privacyMode: Boolean,
    onTogglePrivacy: (Boolean) -> Unit,
    selectedTheme: String,
    onSelectTheme: (String) -> Unit
) {
    ExpressiveHeroShape(step = 1)
    BasicText(
        text = "Access & Style.",
        style = TextStyle(
            color = M3EPlumTokens.TextPrimary,
            fontSize = 29.sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 32.sp,
            letterSpacing = (-0.7).sp
        )
    )
    BasicText(
        text = "Grant storage access, set your network privacy, and pick your theme.",
        style = TextStyle(color = M3EPlumTokens.Muted, fontSize = 13.5.sp, lineHeight = 19.sp)
    )

    // Media & Storage Card
    M3EActionCard(
        title = "Media & Storage",
        subtitle = if (hasMediaPermission) "Granted — ready to scan videos" else "Required to browse local videos",
        buttonText = if (hasMediaPermission) "Granted ✓" else "Allow",
        isGranted = hasMediaPermission,
        onClick = { if (!hasMediaPermission) onRequestMediaPermission() }
    )

    // Notifications Card (Android 13+)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        M3EActionCard(
            title = "Notifications (Optional)",
            subtitle = if (hasNotificationPermission) "Enabled for background play" else "For background media controls",
            buttonText = if (hasNotificationPermission) "Granted ✓" else "Allow",
            isGranted = hasNotificationPermission,
            onClick = { if (!hasNotificationPermission) onRequestNotificationPermission() }
        )
    }

    // Privacy Mode Card
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(M3EPlumTokens.Surface)
            .clickable { onTogglePrivacy(!privacyMode) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            BasicText(
                text = "Privacy / Total Local Mode",
                style = TextStyle(color = M3EPlumTokens.TextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            BasicText(
                text = if (privacyMode)
                    "ON: Blocks internet & LAN (No cast/online subs)"
                else
                    "OFF: Unlocks TV casting, SMB & online subs",
                style = TextStyle(color = M3EPlumTokens.Muted, fontSize = 12.sp, lineHeight = 16.sp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        MorpheSwitch(checked = privacyMode, onCheckedChange = onTogglePrivacy)
    }

    // App Theme Selector Card
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(M3EPlumTokens.Surface)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        BasicText(
            text = "App Theme",
            style = TextStyle(color = M3EPlumTokens.TextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            ONBOARDING_THEMES.forEach { choice ->
                val active = selectedTheme == choice.key
                val chipRadius by animateDpAsState(
                    targetValue = if (active) 24.dp else 14.dp,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "chip_rad_${choice.key}"
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(chipRadius))
                        .background(if (active) M3EPlumTokens.Accent else M3EPlumTokens.SurfaceHigh)
                        .clickable { onSelectTheme(choice.key) }
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .clip(CircleShape)
                            .background(choice.swatch)
                            .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                    )
                    BasicText(
                        text = choice.label,
                        style = TextStyle(
                            color = if (active) M3EPlumTokens.OnAccent else M3EPlumTokens.TextPrimary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun StepPresetPicker(
    selectedPresetName: String,
    onSelectPreset: (String) -> Unit
) {
    ExpressiveHeroShape(step = 2)
    BasicText(
        text = "Pick Your\nPlayer Preset.",
        style = TextStyle(
            color = M3EPlumTokens.TextPrimary,
            fontSize = 29.sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 32.sp,
            letterSpacing = (-0.7).sp
        )
    )
    BasicText(
        text = "Every preset is editable—save your own twist anytime in Layout Studio.",
        style = TextStyle(color = M3EPlumTokens.Muted, fontSize = 13.5.sp, lineHeight = 19.sp)
    )

    StudioTemplates.FACTORY_PRESETS.forEach { preset ->
        val selected = selectedPresetName.equals(preset.name, ignoreCase = true)
        val corner by animateDpAsState(
            targetValue = if (selected) 34.dp else 26.dp,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
            label = "preset_corner_${preset.name}"
        )
        val scale by animateFloatAsState(
            targetValue = if (selected) 1.015f else 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
            label = "preset_scale_${preset.name}"
        )
        val bg = if (selected) {
            lerp(M3EPlumTokens.Surface, M3EPlumTokens.Accent, 0.20f)
        } else {
            M3EPlumTokens.Surface
        }
        val badgeText = when {
            preset.isDefault -> "DEFAULT"
            preset.name == StudioTemplates.PRESET_CLEAN_YOUTUBE -> "OPEN"
            else -> "CLASSIC"
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(RoundedCornerShape(corner))
                .background(bg)
                .then(
                    if (selected) Modifier.border(2.dp, M3EPlumTokens.Accent, RoundedCornerShape(corner))
                    else Modifier
                )
                .clickable { onSelectPreset(preset.name) }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    text = preset.name,
                    style = TextStyle(color = M3EPlumTokens.TextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(8.dp))
                M3EPillBadge(text = badgeText)
            }
            BasicText(
                text = preset.description,
                style = TextStyle(color = M3EPlumTokens.Muted, fontSize = 12.sp, lineHeight = 16.5.sp)
            )
        }
    }
}

@Composable
private fun StepPowerTips() {
    ExpressiveHeroShape(step = 3)
    BasicText(
        text = "You're All Set.",
        style = TextStyle(
            color = M3EPlumTokens.TextPrimary,
            fontSize = 29.sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 32.sp,
            letterSpacing = (-0.7).sp
        )
    )
    BasicText(
        text = "Quick power tips before you dive in:",
        style = TextStyle(color = M3EPlumTokens.Muted, fontSize = 13.5.sp)
    )
    M3ETonalFeatureCard(
        badge = "Studio",
        title = "Settings → Layout Studio",
        body = "Edit any factory preset and save it as your own."
    )
    M3ETonalFeatureCard(
        badge = "Gestures",
        title = "Edge Swipes & Hold 2x",
        body = "Left brightness, right volume, hold right half for 2x speed."
    )
    M3ETonalFeatureCard(
        badge = "Replay",
        title = "Replay Tour Anytime",
        body = "Available under Settings → Lab → Replay Welcome Tour."
    )
}

@Composable
private fun M3ETonalFeatureCard(badge: String, title: String, body: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(M3EPlumTokens.Surface)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        M3EPillBadge(text = badge)
        BasicText(
            text = title,
            style = TextStyle(color = M3EPlumTokens.TextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        BasicText(
            text = body,
            style = TextStyle(color = M3EPlumTokens.Muted, fontSize = 12.sp, lineHeight = 16.5.sp)
        )
    }
}

@Composable
private fun M3EActionCard(
    title: String,
    subtitle: String,
    buttonText: String,
    isGranted: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(M3EPlumTokens.Surface)
            .clickable(enabled = !isGranted) { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            BasicText(
                text = title,
                style = TextStyle(color = M3EPlumTokens.TextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            BasicText(
                text = subtitle,
                style = TextStyle(color = M3EPlumTokens.Muted, fontSize = 12.sp, lineHeight = 16.sp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (isGranted) M3EPlumTokens.GrantedBg else M3EPlumTokens.Accent)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            BasicText(
                text = buttonText,
                style = TextStyle(
                    color = if (isGranted) M3EPlumTokens.GrantedFg else M3EPlumTokens.OnAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun M3EPillBadge(text: String) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(M3EPlumTokens.Accent.copy(alpha = 0.22f))
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        BasicText(
            text = text.uppercase(),
            style = TextStyle(
                color = M3EPlumTokens.Accent,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.6.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
