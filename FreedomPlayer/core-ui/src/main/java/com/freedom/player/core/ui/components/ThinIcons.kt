package com.freedom.player.core.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.R

/**
 * Modern rounded folder silhouette with top-left tab and smooth shoulder slope,
 * matching the visual reference. Dynamically colored via the passed theme token.
 */
@Composable
fun FolderIcon(
    color: Color = Color.White,
    modifier: Modifier = Modifier.size(width = 78.dp, height = 56.dp),
    showOutline: Boolean = false,
    outlineColor: Color = Color.White.copy(alpha = 0.85f),
    outlineWidth: Dp = 1.2.dp
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val cornerRadius = h * 0.16f
        val tabWidth = w * 0.38f
        val slopeWidth = w * 0.11f
        val shoulderY = h * 0.14f

        val path = Path().apply {
            moveTo(cornerRadius, 0f)
            lineTo(tabWidth, 0f)
            cubicTo(
                tabWidth + slopeWidth * 0.38f, 0f,
                tabWidth + slopeWidth * 0.62f, shoulderY,
                tabWidth + slopeWidth, shoulderY
            )
            lineTo(w - cornerRadius, shoulderY)
            quadraticBezierTo(w, shoulderY, w, shoulderY + cornerRadius)
            lineTo(w, h - cornerRadius)
            quadraticBezierTo(w, h, w - cornerRadius, h)
            lineTo(cornerRadius, h)
            quadraticBezierTo(0f, h, 0f, h - cornerRadius)
            lineTo(0f, cornerRadius)
            quadraticBezierTo(0f, 0f, cornerRadius, 0f)
            close()
        }
        drawPath(path, color)
        if (showOutline) {
            drawPath(path, outlineColor, style = Stroke(width = outlineWidth.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/** Clapperboard silhouette — missing-thumbnail placeholder for video rows/cards, matching
 *  Next Player's reference fallback icon rather than a plain generic video glyph. */
@Composable
fun ClapperboardIcon(color: Color = Color.White, modifier: Modifier = Modifier.size(40.dp)) {
    Image(
        painter = painterResource(R.drawable.ic_m3_movie),
        contentDescription = "Video",
        colorFilter = ColorFilter.tint(color),
        modifier = modifier
    )
}

// Browser Action Bar Icons switched to authentic Material 3 Rounded drawables
@Composable
fun SearchIcon(
    color: Color = Color.White,
    thickness: Float = 3f,
    size: Dp = 24.dp,
    onClick: (() -> Unit)? = null
) {
    if (onClick != null) {
        Box(
            modifier = Modifier
                .touchTarget()
                .size(40.dp)
                .clip(CircleShape)
                .clickable { onClick() },
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.drawable.ic_m3_search),
                contentDescription = "Search",
                colorFilter = ColorFilter.tint(color),
                modifier = Modifier.size(size)
            )
        }
    } else {
        Image(
            painter = painterResource(R.drawable.ic_m3_search),
            contentDescription = "Search",
            colorFilter = ColorFilter.tint(color),
            modifier = Modifier.size(size)
        )
    }
}

@Composable
fun HamburgerIcon(
    color: Color = Color.White,
    thickness: Float = 3f,
    size: Dp = 24.dp,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .touchTarget()
            .size(40.dp)
            .clip(CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.ic_m3_menu),
            contentDescription = "Menu",
            colorFilter = ColorFilter.tint(color),
            modifier = Modifier.size(size)
        )
    }
}

@Composable
fun SortBarsIcon(
    color: Color = Color.White,
    size: Dp = 20.dp,
    onClick: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .touchTarget()
            .size(40.dp)
            .clip(CircleShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val stroke = 1.9f.dp.toPx()
            drawLine(color, Offset(0f, h * 0.20f), Offset(w, h * 0.20f), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(color, Offset(0f, h * 0.50f), Offset(w * 0.68f, h * 0.50f), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(color, Offset(0f, h * 0.80f), Offset(w * 0.36f, h * 0.80f), strokeWidth = stroke, cap = StrokeCap.Round)
        }
    }
}

@Composable
fun FilterSlidersIcon(
    color: Color = Color.White,
    thickness: Float = 3f,
    size: Dp = 24.dp,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .touchTarget()
            .size(40.dp)
            .clip(CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.ic_m3_tune),
            contentDescription = "Filters",
            colorFilter = ColorFilter.tint(color),
            modifier = Modifier.size(size)
        )
    }
}

@Composable
fun ThreeDotsIcon(
    color: Color = Color.White,
    thickness: Float = 3f,
    size: Dp = 24.dp,
    onClick: (() -> Unit)? = null
) {
    if (onClick != null) {
        Box(
            modifier = Modifier
                .touchTarget()
                .size(40.dp)
                .clip(CircleShape)
                .clickable { onClick() },
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.drawable.ic_m3_overflow),
                contentDescription = "More",
                colorFilter = ColorFilter.tint(color),
                modifier = Modifier.size(size)
            )
        }
    } else {
        Image(
            painter = painterResource(R.drawable.ic_m3_overflow),
            contentDescription = "More",
            colorFilter = ColorFilter.tint(color),
            modifier = Modifier.size(size)
        )
    }
}

// Play/Pause switched from hand-drawn Canvas outlines to Next Player's actual filled
// Material-style vector icons (GPL-3.0, same license as this project — see
// reference/nextplayer/core/ui/src/main/res/drawable/ic_play.xml, ic_pause.xml) per
// user request: noticeably more polished/recognizable than the thin-line originals.
@Composable
fun PlayIcon(color: Color = Color.White, thickness: Float = 3f, size: Dp = 24.dp, onClick: (() -> Unit)? = null) {
    // onClick is nullable because this icon is also used purely decoratively (e.g. the
    // "play" overlay centered on a file card thumbnail) — unconditionally wrapping every
    // instance in .clickable{} would install a real (if empty) click target exactly where
    // a decorative icon sits, silently swallowing taps meant for whatever is underneath it
    // (this is exactly what broke tapping a video card: the real click handler was on the
    // card's outer Column, but this icon's own dead clickable sat on top of it, dead center).
    val base = Modifier.size(size)
    Image(
        painter = painterResource(R.drawable.ic_m3_play),
        contentDescription = null,
        colorFilter = ColorFilter.tint(color),
        modifier = if (onClick != null) base.clickable { onClick() } else base
    )
}

@Composable
fun PauseIcon(color: Color = Color.White, thickness: Float = 3f, size: Dp = 24.dp, onClick: (() -> Unit)? = null) {
    val base = Modifier.size(size)
    Image(
        painter = painterResource(R.drawable.ic_m3_pause),
        contentDescription = null,
        colorFilter = ColorFilter.tint(color),
        modifier = if (onClick != null) base.clickable { onClick() } else base
    )
}

/**
 * Canonical 42dp Touch Target Header Button for video player top bar.
 * Supports per-mode Glass Discs (34dp frosted disc with 2.0f thin stroke)
 * and Frameless mode (bare floating icon with 2.8f solid stroke).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HeaderIconButton(
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    active: Boolean = false,
    activeColor: Color = LocalFreedomColors.current.accent,
    isGlassStyle: Boolean = true,
    modifier: Modifier = Modifier,
    icon: @Composable (thickness: Float, size: Dp) -> Unit
) {
    val clickModifier = if (onLongClick != null) {
        Modifier.combinedClickable(
            onClick = onClick,
            onLongClick = onLongClick
        )
    } else {
        Modifier.clickable(onClick = onClick)
    }

    Box(
        modifier = modifier
            .touchTarget()
            .size(42.dp)
            .clip(CircleShape)
            .then(clickModifier),
        contentAlignment = Alignment.Center
    ) {
        if (isGlassStyle) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        if (active) activeColor.copy(alpha = 0.32f) else Color.White.copy(alpha = 0.09f)
                    )
                    .border(
                        0.75.dp,
                        if (active) activeColor.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.18f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                icon(2.0f, 20.dp)
            }
        } else {
            icon(2.8f, 22.dp)
        }
    }
}

@Composable
fun BackIcon(color: Color = Color.White, thickness: Float = 2.8f, size: Dp = 24.dp, onClick: (() -> Unit)? = null) {
    val content: @Composable () -> Unit = {
        Image(
            painter = painterResource(R.drawable.ic_m3_back),
            contentDescription = "Back",
            colorFilter = ColorFilter.tint(color),
            modifier = Modifier.size(size)
        )
    }
    if (onClick != null) {
        Box(
            modifier = Modifier
                .touchTarget()
                .size(40.dp)
                .clip(CircleShape)
                .clickable { onClick() },
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    } else {
        content()
    }
}


@Composable
fun PlayFabIcon(color: Color = Color.White, thickness: Float = 2.8f, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(56.dp).padding(16.dp)) {
        // Draw the play triangle inside the FAB
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(size.width * 0.3f, 0f)
            lineTo(size.width * 0.8f, size.height / 2)
            lineTo(size.width * 0.3f, size.height)
            close()
        }
        drawPath(path, color, style = androidx.compose.ui.graphics.drawscope.Stroke(width = thickness))
    }
}

// Thin outline padlock supporting adaptive stroke thickness (2.0f glass vs 2.8f frameless)
@Composable
fun LockIcon(color: Color = Color.White, thickness: Float = 2.8f, size: Dp = 24.dp, onClick: (() -> Unit)? = null) {
    val base = Modifier.size(size)
    Canvas(modifier = (if (onClick != null) base.clickable { onClick() } else base).padding(2.5.dp)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = thickness

        // 1. Shackle (arched U-tube on top)
        val shacklePath = Path().apply {
            moveTo(w * 0.30f, h * 0.44f)
            lineTo(w * 0.30f, h * 0.26f)
            arcTo(
                rect = Rect(w * 0.30f, h * 0.08f, w * 0.70f, h * 0.46f),
                startAngleDegrees = 180f,
                sweepAngleDegrees = 180f,
                forceMoveTo = false
            )
            lineTo(w * 0.70f, h * 0.44f)
        }
        drawPath(shacklePath, color, style = Stroke(width = stroke, cap = StrokeCap.Round))

        // 2. Lock body (rounded rectangle in bottom half)
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.18f, h * 0.44f),
            size = Size(w * 0.64f, h * 0.46f),
            cornerRadius = CornerRadius(2.5f.dp.toPx()),
            style = Stroke(width = stroke)
        )

        // 3. Keyhole (circular pin + vertical slot)
        drawCircle(
            color = color,
            radius = stroke * 0.85f,
            center = Offset(w * 0.50f, h * 0.62f)
        )
        drawLine(
            color = color,
            start = Offset(w * 0.50f, h * 0.62f),
            end = Offset(w * 0.50f, h * 0.75f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun SolidLockIcon(color: Color = Color.White, size: Dp = 32.dp, onClick: (() -> Unit)? = null) {
    val base = Modifier.size(size)
    Image(
        painter = androidx.compose.ui.res.painterResource(com.freedom.player.core.ui.R.drawable.ic_m3_lock),
        contentDescription = null,
        colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(color),
        modifier = if (onClick != null) base.clickable { onClick() } else base
    )
}


@Composable
fun PrevIcon(color: Color = Color.White, thickness: Float = 2.8f, size: Dp = 32.dp, onClick: (() -> Unit)? = null) {
    val base = Modifier.size(size)
    Image(
        painter = painterResource(R.drawable.ic_m3_prev),
        contentDescription = null,
        colorFilter = ColorFilter.tint(color),
        modifier = if (onClick != null) base.clickable { onClick() } else base
    )
}

@Composable
fun NextIcon(color: Color = Color.White, thickness: Float = 2.8f, size: Dp = 32.dp, onClick: (() -> Unit)? = null) {
    val base = Modifier.size(size)
    Image(
        painter = painterResource(R.drawable.ic_m3_next),
        contentDescription = null,
        colorFilter = ColorFilter.tint(color),
        modifier = if (onClick != null) base.clickable { onClick() } else base
    )
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun AspectIcon(
    color: Color = Color.White,
    thickness: Float = 2.8f,
    size: Dp = 24.dp,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val clickModifier = when {
        onClick != null && onLongClick != null -> Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
        onClick != null -> Modifier.clickable { onClick() }
        else -> Modifier
    }
    Image(
        painter = painterResource(R.drawable.ic_m3_aspect_ratio),
        contentDescription = null,
        colorFilter = ColorFilter.tint(color),
        modifier = Modifier.size(size).then(clickModifier)
    )
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun CCIcon(
    enabled: Boolean = true,
    hasSubtitles: Boolean = true,
    color: Color? = null,
    thickness: Float = 2.8f,
    size: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val clickModifier = when {
        onClick != null && onLongClick != null -> Modifier.combinedClickable(
            onClick = onClick,
            onLongClick = onLongClick
        )
        onClick != null -> Modifier.clickable { onClick() }
        else -> Modifier
    }

    if (color != null) {
        Image(
            painter = painterResource(R.drawable.ic_m3_subtitles),
            contentDescription = null,
            colorFilter = ColorFilter.tint(color),
            modifier = Modifier.size(size).then(clickModifier)
        )
        return
    }

    // Option A Smart Monochrome State:
    // Status 1 (Subtitles ON): Crisp 100% white [CC] icon with active underline bar underneath
    // Status 2 (Subtitles OFF): Translucent white [CC] icon (40% opacity) with crisp diagonal strikethrough slash
    // Status 3 (No Subtitles in File): Faintly dimmed white [CC] icon (20% opacity)
    val iconAlpha = when {
        !hasSubtitles -> 0.20f
        enabled -> 1.0f
        else -> 0.40f
    }

    Box(
        modifier = Modifier
            .size(width = size + 4.dp, height = size + 4.dp)
            .then(clickModifier),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.ic_m3_subtitles),
            contentDescription = if (enabled) "Subtitles On" else "Subtitles Off",
            colorFilter = ColorFilter.tint(Color.White.copy(alpha = iconAlpha)),
            modifier = Modifier.size(size)
        )

        if (enabled && hasSubtitles) {
            // Status 1: Solid white micro-underline bar directly underneath the [CC] icon
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .size(width = size * 0.70f, height = 2.dp)
                    .background(Color.White, RoundedCornerShape(1.dp))
            )
        } else if (!enabled && hasSubtitles) {
            // Status 2: Clean 45° diagonal strikethrough slash with contrast outline
            Canvas(modifier = Modifier.size(size)) {
                val w = this.size.width
                val h = this.size.height
                // Dark outline behind slash for legibility over light video content
                drawLine(
                    color = Color.Black.copy(alpha = 0.65f),
                    start = Offset(w * 0.15f, h * 0.85f),
                    end = Offset(w * 0.85f, h * 0.15f),
                    strokeWidth = 2.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
                // Crisp white diagonal slash
                drawLine(
                    color = Color.White.copy(alpha = 0.85f),
                    start = Offset(w * 0.15f, h * 0.85f),
                    end = Offset(w * 0.85f, h * 0.15f),
                    strokeWidth = 1.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
fun HeadphonesIcon(color: Color = Color.White, thickness: Float = 2.8f, onClick: () -> Unit = {}) {
    Image(
        painter = painterResource(R.drawable.ic_m3_audio_track),
        contentDescription = "Audio Track",
        colorFilter = ColorFilter.tint(color),
        modifier = Modifier.touchTarget().size(24.dp).clickable { onClick() }
    )
}

@Composable
fun SeekBack10Icon(color: Color = Color.White, thickness: Float = 2.8f, iconSize: Dp = 32.dp, onClick: () -> Unit = {}) {
    Image(
        painter = painterResource(R.drawable.ic_m3_seek_back_10),
        contentDescription = "Rewind 10s",
        colorFilter = ColorFilter.tint(color),
        modifier = Modifier.touchTarget().size(iconSize).clickable { onClick() }
    )
}

@Composable
fun SeekForward10Icon(color: Color = Color.White, thickness: Float = 2.8f, iconSize: Dp = 32.dp, onClick: () -> Unit = {}) {
    Image(
        painter = painterResource(R.drawable.ic_m3_seek_fwd_10),
        contentDescription = "Forward 10s",
        colorFilter = ColorFilter.tint(color),
        modifier = Modifier.size(iconSize).clickable { onClick() }
    )
}

@Composable
fun SeekBack5Icon(color: Color = Color.White, thickness: Float = 2.8f, iconSize: Dp = 24.dp, onClick: () -> Unit = {}) {
    Image(
        painter = painterResource(R.drawable.ic_m3_seek_back_10),
        contentDescription = "Seek back 5s",
        colorFilter = ColorFilter.tint(color),
        modifier = Modifier.size(iconSize).clickable { onClick() }
    )
}

@Composable
fun SeekForward5Icon(color: Color = Color.White, thickness: Float = 2.8f, iconSize: Dp = 24.dp, onClick: () -> Unit = {}) {
    Image(
        painter = painterResource(R.drawable.ic_m3_seek_fwd_10),
        contentDescription = "Seek forward 5s",
        colorFilter = ColorFilter.tint(color),
        modifier = Modifier.size(iconSize).clickable { onClick() }
    )
}

@Composable
fun VolumeIcon(color: Color = Color.White, thickness: Float = 2.8f, size: Dp = 24.dp, onClick: (() -> Unit)? = null) {
    val base = Modifier.size(size)
    Image(
        painter = painterResource(R.drawable.ic_m3_volume_up),
        contentDescription = "Volume",
        colorFilter = ColorFilter.tint(color),
        modifier = if (onClick != null) base.clickable { onClick() } else base
    )
}

@Composable
fun BrightnessIcon(color: Color = Color.White, thickness: Float = 2f, size: Dp = 32.dp) {
    Image(
        painter = painterResource(R.drawable.ic_m3_brightness),
        contentDescription = "Brightness",
        colorFilter = ColorFilter.tint(color),
        modifier = Modifier.size(size)
    )
}

// ---- Long-Press Ribbon icons (8 total per design-choices.md) ----

@Composable
fun SelectAllIcon(color: Color = Color.White, thickness: Float = 2.8f) {
    Image(
        painter = painterResource(R.drawable.ic_m3_select_all),
        contentDescription = "Select All",
        colorFilter = ColorFilter.tint(color),
        modifier = Modifier.size(22.dp)
    )
}

@Composable
fun MarkAsIcon(color: Color = Color.White, thickness: Float = 2.8f) {
    Image(
        painter = painterResource(R.drawable.ic_m3_bookmark),
        contentDescription = "Mark As",
        colorFilter = ColorFilter.tint(color),
        modifier = Modifier.size(22.dp)
    )
}

@Composable
fun BackArrowIcon(color: Color = Color.White, iconSize: androidx.compose.ui.unit.Dp = 24.dp, strokeWidth: Float = 2.4f) {
    Image(
        painter = painterResource(R.drawable.ic_m3_back),
        contentDescription = "Back",
        colorFilter = ColorFilter.tint(color),
        modifier = Modifier.size(iconSize)
    )
}

@Composable
fun RenameIcon(color: Color = Color.White, thickness: Float = 3.0f) {
    Image(
        painter = painterResource(R.drawable.ic_m3_edit),
        contentDescription = "Rename",
        colorFilter = ColorFilter.tint(color),
        modifier = Modifier.size(24.dp)
    )
}

@Composable
fun DeleteIcon(color: Color = Color.White, thickness: Float = 2.4f) {
    Image(
        painter = painterResource(R.drawable.ic_m3_delete),
        contentDescription = "Delete",
        colorFilter = ColorFilter.tint(color),
        modifier = Modifier.size(24.dp)
    )
}

@Composable
fun CopyToIcon(color: Color = Color.White, thickness: Float = 2.8f) {
    Image(
        painter = painterResource(R.drawable.ic_m3_content_copy),
        contentDescription = "Copy To",
        colorFilter = ColorFilter.tint(color),
        modifier = Modifier.size(22.dp)
    )
}

@Composable
fun CutToIcon(color: Color = Color.White, thickness: Float = 2.8f) {
    Image(
        painter = painterResource(R.drawable.ic_m3_content_cut),
        contentDescription = "Cut To",
        colorFilter = ColorFilter.tint(color),
        modifier = Modifier.size(22.dp)
    )
}

@Composable
fun ShareRibbonIcon(color: Color = Color.White, thickness: Float = 2.8f) {
    Image(
        painter = painterResource(R.drawable.ic_m3_share),
        contentDescription = "Share",
        colorFilter = ColorFilter.tint(color),
        modifier = Modifier.size(22.dp)
    )
}

@Composable
fun InfoIcon(color: Color = Color.White, thickness: Float = 2.4f) {
    Image(
        painter = painterResource(R.drawable.ic_m3_info),
        contentDescription = "Info",
        colorFilter = ColorFilter.tint(color),
        modifier = Modifier.size(24.dp)
    )
}

/**
 * Tactical Multi-Action Diamond / Crosshair Glyph for the Super Button.
 * - Center Diamond: Aspect ratio engine (tap to cycle, long hold to reset)
 * - Left/Right Chevrons: 5-gear speed shifter (horizontal bowstring drag)
 * - Top Arrow: Screen orientation flip (vertical drag)
 */
@Composable
fun SuperButtonReticleIcon(
    color: Color = Color.White,
    thickness: Float = 2.4f,
    iconSize: Dp = 24.dp
) {
    Canvas(modifier = Modifier.size(iconSize).padding(2.dp)) {
        val stroke = thickness.dp.toPx()
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        // 1. Central Diamond (Aspect Engine Core)
        val diamondRadiusX = w * 0.28f
        val diamondRadiusY = h * 0.28f
        val diamondPath = Path().apply {
            moveTo(cx, cy - diamondRadiusY)
            lineTo(cx + diamondRadiusX, cy)
            lineTo(cx, cy + diamondRadiusY)
            lineTo(cx - diamondRadiusX, cy)
            close()
        }
        drawPath(
            path = diamondPath,
            color = color,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // 2. Horizontal Speed Notches / Chevrons (Left & Right)
        val leftChevronPath = Path().apply {
            moveTo(cx - diamondRadiusX - w * 0.04f, cy - h * 0.12f)
            lineTo(cx - diamondRadiusX - w * 0.15f, cy)
            lineTo(cx - diamondRadiusX - w * 0.04f, cy + h * 0.12f)
        }
        drawPath(
            path = leftChevronPath,
            color = color,
            style = Stroke(width = stroke * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        val rightChevronPath = Path().apply {
            moveTo(cx + diamondRadiusX + w * 0.04f, cy - h * 0.12f)
            lineTo(cx + diamondRadiusX + w * 0.15f, cy)
            lineTo(cx + diamondRadiusX + w * 0.04f, cy + h * 0.12f)
        }
        drawPath(
            path = rightChevronPath,
            color = color,
            style = Stroke(width = stroke * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // 3. Vertical Orientation Pip (Upward Arrow ▲)
        val topPipPath = Path().apply {
            moveTo(cx - w * 0.10f, cy - diamondRadiusY - h * 0.04f)
            lineTo(cx, cy - diamondRadiusY - h * 0.15f)
            lineTo(cx + w * 0.10f, cy - diamondRadiusY - h * 0.04f)
        }
        drawPath(
            path = topPipPath,
            color = color,
            style = Stroke(width = stroke * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

