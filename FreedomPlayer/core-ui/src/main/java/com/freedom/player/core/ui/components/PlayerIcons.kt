package com.freedom.player.core.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.material.icons.filled.Cast
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.freedom.player.core.ui.R

/** off -> playlist loop -> single loop -> off, matching the bubble's loopBtn state cycle. */
enum class LoopState { OFF, PLAYLIST, SINGLE }

// Switched to Next Player's own per-state vector icons (ic_loop_off/ic_loop_all/
// ic_loop_one) — same GPL-3.0 reasoning as the transport-control icons swapped
// earlier this session. These map 1:1 onto our own LoopState enum already, so no
// hand-drawn "1" overlay hack needed for the single-loop state anymore.
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LoopIcon(
    state: LoopState,
    color: Color = Color.White,
    thickness: Float = 3f,
    size: Dp = 18.dp,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val drawableId = when (state) {
        LoopState.OFF -> R.drawable.ic_m3_loop
        LoopState.PLAYLIST -> R.drawable.ic_m3_loop
        LoopState.SINGLE -> R.drawable.ic_m3_loop_one
    }
    val clickMod = when {
        onClick != null && onLongClick != null -> Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
        onClick != null -> Modifier.clickable { onClick() }
        else -> Modifier
    }
    Image(
        painter = painterResource(drawableId),
        contentDescription = "Loop",
        colorFilter = ColorFilter.tint(color),
        modifier = Modifier.size(size).then(clickMod)
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RotateIcon(
    color: Color = Color.White,
    thickness: Float = 2.8f,
    size: Dp = 18.dp,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val clickMod = when {
        onClick != null && onLongClick != null -> Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
        onClick != null -> Modifier.clickable { onClick() }
        else -> Modifier
    }
    Image(
        painter = painterResource(R.drawable.ic_m3_rotate),
        contentDescription = "Rotate",
        colorFilter = ColorFilter.tint(color),
        modifier = Modifier.size(size).then(clickMod)
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FullscreenExpandIcon(
    color: Color = Color.White,
    size: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val clickMod = when {
        onClick != null && onLongClick != null -> Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
        onClick != null -> Modifier.clickable { onClick() }
        else -> Modifier
    }
    Image(
        painter = painterResource(R.drawable.ic_m3_fullscreen_expand),
        contentDescription = "Fullscreen",
        colorFilter = ColorFilter.tint(color),
        modifier = Modifier.size(size).then(clickMod)
    )
}

/**
 * Chevron used for the bubble-group collapse toggle; rotate 180deg via Modifier.rotate at
 * call site. onClick is nullable — both call sites wrap this in their own outer clickable
 * Box for the actual toggle, and unconditionally adding a second (even empty) clickable
 * here would swallow the tap before it reaches that outer handler (the same bug that broke
 * tapping a video card's thumbnail via its nested decorative PlayIcon).
 */
@Composable
fun ChevronIcon(color: Color = Color.White, thickness: Float = 3f, onClick: (() -> Unit)? = null) {
    val base = Modifier.touchTarget().size(20.dp)
    Image(
        painter = painterResource(R.drawable.ic_m3_dropdown_chevron),
        contentDescription = "Chevron",
        colorFilter = ColorFilter.tint(color),
        modifier = if (onClick != null) base.clickable { onClick() } else base
    )
}

/**
 * Authentic downward chevron (⌄) for dropdown panels and expandable headers.
 */
@Composable
fun ChevronDownIcon(color: Color = Color.White, thickness: Float = 2.6f, iconSize: Dp = 18.dp, onClick: (() -> Unit)? = null) {
    val base = Modifier.size(iconSize)
    Image(
        painter = painterResource(R.drawable.ic_m3_dropdown_chevron),
        contentDescription = "Chevron",
        colorFilter = ColorFilter.tint(color),
        modifier = if (onClick != null) base.clickable { onClick() } else base
    )
}

/**
 * Authentic vector pin / thumbtack icon for floating action pins.
 */
@Composable
fun FloatingPinIcon(
    color: Color = Color.White,
    thickness: Float = 2.4f,
    size: Dp = 19.dp,
    onClick: (() -> Unit)? = null
) {
    val mod = if (onClick != null) Modifier.size(size).clickable { onClick() } else Modifier.size(size)
    Image(
        painter = painterResource(R.drawable.ic_m3_floating_pin),
        contentDescription = "Pin",
        colorFilter = ColorFilter.tint(color),
        modifier = mod
    )
}

/**
 * Authentic vector shuffle glyph.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ShuffleIcon(
    color: Color = Color.White,
    thickness: Float = 2.2f,
    size: Dp = 19.dp,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val clickMod = when {
        onClick != null && onLongClick != null -> Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
        onClick != null -> Modifier.clickable { onClick() }
        else -> Modifier
    }
    Image(
        painter = painterResource(R.drawable.ic_m3_shuffle),
        contentDescription = "Shuffle",
        colorFilter = ColorFilter.tint(color),
        modifier = Modifier.size(size).then(clickMod)
    )
}

@Composable
fun PiPIcon(color: Color = Color.White, thickness: Float = 2.8f, size: Dp = 18.dp, onClick: (() -> Unit)? = null) {
    val mod = if (onClick != null) Modifier.size(size).clickable { onClick() } else Modifier.size(size)
    Image(
        painter = painterResource(R.drawable.ic_m3_pip),
        contentDescription = "PiP",
        colorFilter = ColorFilter.tint(color),
        modifier = mod
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BackgroundPlayIcon(
    color: Color = Color.White,
    active: Boolean = false,
    size: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val clickMod = when {
        onClick != null && onLongClick != null -> Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
        onClick != null -> Modifier.clickable { onClick() }
        else -> Modifier
    }
    val res = if (active) R.drawable.ic_m3_background_play else R.drawable.ic_ms_headphones
    Image(
        painter = painterResource(res),
        contentDescription = "Background Play",
        colorFilter = ColorFilter.tint(color),
        modifier = Modifier.size(size).then(clickMod)
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EqualizerIcon(
    color: Color = Color.White,
    size: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val clickMod = when {
        onClick != null && onLongClick != null -> Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
        onClick != null -> Modifier.clickable { onClick() }
        else -> Modifier
    }
    Image(
        painter = painterResource(R.drawable.ic_m3_equalizer),
        contentDescription = "Equalizer",
        colorFilter = ColorFilter.tint(color),
        modifier = Modifier.size(size).then(clickMod)
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MuteSpeakerIcon(
    color: Color = Color.White,
    isMuted: Boolean = false,
    size: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val clickMod = when {
        onClick != null && onLongClick != null -> Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
        onClick != null -> Modifier.clickable { onClick() }
        else -> Modifier
    }
    val muteRes = if (isMuted) R.drawable.ic_m3_mute else R.drawable.ic_m3_volume_up
    Image(
        painter = painterResource(muteRes),
        contentDescription = if (isMuted) "Mute" else "Volume",
        colorFilter = ColorFilter.tint(color),
        modifier = Modifier.size(size).then(clickMod)
    )
}

/** Distinct from HamburgerIcon (3 equal lines) — a mixed-length "list" glyph for the chapters/playlist button. */
@Composable
fun ChapterListIcon(color: Color = Color.White, thickness: Float = 3f, iconSize: androidx.compose.ui.unit.Dp = 22.dp, onClick: () -> Unit = {}) {
    Image(
        painter = painterResource(R.drawable.ic_m3_chapters),
        contentDescription = "Chapters",
        colorFilter = ColorFilter.tint(color),
        modifier = Modifier.size(iconSize).clickable { onClick() }
    )
}

@Composable
fun CloseIcon(color: Color = Color.White, thickness: Float = 3f, size: Dp = 20.dp, onClick: () -> Unit = {}) {
    Image(
        painter = painterResource(R.drawable.ic_m3_close),
        contentDescription = "Close",
        colorFilter = ColorFilter.tint(color),
        modifier = Modifier.size(size).clickable { onClick() }
    )
}

// Standard Material "Cast" icon (Apache-2.0, material-icons-extended) — Next Player has
// no casting feature to have drawn one for.
@Composable
fun CastIcon(color: Color = Color.White, thickness: Float = 2.8f, size: Dp = 22.dp, onClick: (() -> Unit)? = null) {
    val mod = Modifier.size(size).let { if (onClick != null) it.clickable { onClick() } else it }
    Image(
        painter = painterResource(R.drawable.ic_m3_cast),
        contentDescription = "Cast",
        colorFilter = ColorFilter.tint(color),
        modifier = mod
    )
}

/**
 * Material 3 Rounded Cast / FCast receiver glyph.
 */
@Composable
fun FCastIcon(
    color: Color = Color.White,
    thickness: Float = 2.0f,
    size: Dp = 20.dp,
    onClick: (() -> Unit)? = null
) {
    val mod = Modifier
        .size(size)
        .let { if (onClick != null) it.clickable { onClick() } else it }
    Image(
        painter = painterResource(R.drawable.ic_m3_cast),
        contentDescription = "FCast",
        colorFilter = ColorFilter.tint(color),
        modifier = mod
    )
}

/**
 * QR Code scanner viewfinder glyph.
 */
@Composable
fun QrScanIcon(color: Color = Color.White, size: Dp = 20.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size).padding(2.dp)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = 1.8f.dp.toPx()
        val corner = w * 0.28f

        // Top-left
        drawLine(color, Offset(0f, 0f), Offset(corner, 0f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(0f, 0f), Offset(0f, corner), strokeWidth = stroke, cap = StrokeCap.Round)

        // Top-right
        drawLine(color, Offset(w - corner, 0f), Offset(w, 0f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(w, 0f), Offset(w, corner), strokeWidth = stroke, cap = StrokeCap.Round)

        // Bottom-left
        drawLine(color, Offset(0f, h - corner), Offset(0f, h), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(0f, h), Offset(corner, h), strokeWidth = stroke, cap = StrokeCap.Round)

        // Bottom-right
        drawLine(color, Offset(w - corner, h), Offset(w, h), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(w, h - corner), Offset(w, h), strokeWidth = stroke, cap = StrokeCap.Round)

        // Center scan laser beam
        drawLine(color.copy(alpha = 0.9f), Offset(w * 0.20f, h * 0.5f), Offset(w * 0.80f, h * 0.5f), strokeWidth = stroke * 0.85f, cap = StrokeCap.Round)
    }
}

@Composable
fun UnlockIcon(color: Color = Color.White, thickness: Float = 2.8f, size: Dp = 40.dp, onClick: () -> Unit = {}) {
    Image(
        painter = painterResource(R.drawable.ic_m3_lock_open),
        contentDescription = "Unlock",
        colorFilter = ColorFilter.tint(color),
        modifier = Modifier.size(size).clickable { onClick() }
    )
}

/**
 * Dedicated "add bookmark at current position" button — replaces the old long-press-on-
 * progress-bar gesture (GOM Player-style: a real button, not a hidden gesture), which
 * raced against the progress bar's own tap-to-seek detector and never reliably fired.
 * Standard bookmark-ribbon glyph: a rectangle with a V notch cut into the bottom edge.
 */
/** Reserved slot in the floating bubble row (8th icon per design-choices.md) — not wired to a real feature yet. */
@Composable
fun PlusIcon(color: Color = Color.White, thickness: Float = 3f, onClick: () -> Unit = {}) {
    Image(
        painter = painterResource(R.drawable.ic_m3_add),
        contentDescription = "Add",
        colorFilter = ColorFilter.tint(color),
        modifier = Modifier.touchTarget().size(18.dp).clickable { onClick() }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BookmarkIcon(
    color: Color = Color.White,
    active: Boolean = false,
    thickness: Float = 2.8f,
    iconSize: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val clickMod = when {
        onClick != null && onLongClick != null -> Modifier.touchTarget().combinedClickable(onClick = onClick, onLongClick = onLongClick)
        onClick != null -> Modifier.touchTarget().clickable { onClick() }
        else -> Modifier
    }
    val bookmarkRes = if (active) R.drawable.ic_m3_bookmark_filled else R.drawable.ic_m3_bookmark
    Image(
        painter = painterResource(bookmarkRes),
        contentDescription = "Bookmark",
        colorFilter = ColorFilter.tint(color),
        modifier = Modifier.size(iconSize).then(clickMod)
    )
}

@Composable
fun StarIcon(
    color: Color = Color(0xFFFFD700),
    modifier: Modifier = Modifier.size(16.dp),
    onClick: (() -> Unit)? = null
) {
    val finalMod = if (onClick != null) modifier.touchTarget().clickable { onClick() } else modifier
    Image(
        painter = painterResource(R.drawable.ic_m3_star),
        contentDescription = "Star",
        colorFilter = ColorFilter.tint(color),
        modifier = finalMod
    )
}

@Composable
fun MinimizeIcon(
    color: Color = Color.White,
    thickness: Float = 2.5f,
    size: Dp = 18.dp,
    modifier: Modifier = Modifier.size(size),
    onClick: (() -> Unit)? = null
) {
    val finalMod = if (onClick != null) modifier.touchTarget().clickable { onClick() } else modifier
    Canvas(modifier = finalMod) {
        val w = this.size.width
        val h = this.size.height
        drawLine(
            color = color,
            start = Offset(w * 0.2f, h * 0.75f),
            end = Offset(w * 0.8f, h * 0.75f),
            strokeWidth = thickness,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Universal Prohibited / No Entry / Round Slash Icon (⊘).
 * Renders an authentic round circle with a 45-degree diagonal slash.
 */
@Composable
fun ProhibitedSlashIcon(
    color: Color = Color(0xFFFFB74D),
    size: Dp = 14.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val strokeWidth = (this.size.minDimension * 0.14f).coerceAtLeast(1.5f)
        val radius = (this.size.minDimension - strokeWidth) / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)

        // Outer circle
        drawCircle(
            color = color,
            radius = radius,
            center = center,
            style = Stroke(width = strokeWidth)
        )

        // Diagonal slash from top-left to bottom-right (45 degrees)
        val offsetCoord = radius * 0.7071f
        drawLine(
            color = color,
            start = Offset(center.x - offsetCoord, center.y - offsetCoord),
            end = Offset(center.x + offsetCoord, center.y + offsetCoord),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}
