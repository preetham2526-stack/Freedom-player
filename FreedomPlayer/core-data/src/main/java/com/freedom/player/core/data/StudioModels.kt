package com.freedom.player.core.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentHashMap

/**
 * Standard spatial zone identifiers for the Custom Layout Studio (Mode 5).
 * Represents standard section identifiers and factory defaults.
 */
object StudioZoneId {
    const val TOP_HEADER = "top_header"
    const val TOOL_SHELF = "tool_shelf"
    const val CENTER_STAGE = "center_stage"
    const val ABOVE_PROGRESS = "above_progress"
    const val PROGRESS_BAR = "progress_bar"
    const val BOTTOM_TRANSPORT = "bottom_transport"
    const val LEFT_THUMB = "left_thumb"
    const val RIGHT_THUMB = "right_thumb"

    val ALL = listOf(
        TOP_HEADER,
        TOOL_SHELF,
        CENTER_STAGE,
        ABOVE_PROGRESS,
        PROGRESS_BAR,
        BOTTOM_TRANSPORT,
        LEFT_THUMB,
        RIGHT_THUMB
    )

    fun displayName(zoneId: String): String = when (zoneId) {
        TOP_HEADER -> "Top Header"
        TOOL_SHELF -> "Tool Shelf"
        CENTER_STAGE -> "Center Stage"
        ABOVE_PROGRESS -> "Above Progress"
        PROGRESS_BAR -> "Progress Bar"
        BOTTOM_TRANSPORT -> "Bottom Transport"
        LEFT_THUMB -> "Left Thumb"
        RIGHT_THUMB -> "Right Thumb"
        else -> zoneId.replace('_', ' ').replaceFirstChar { it.uppercase() }
    }

    fun defaultYPercent(zoneId: String): Float = when (zoneId) {
        TOP_HEADER -> 0.05f
        TOOL_SHELF -> 0.16f
        CENTER_STAGE -> 0.50f
        ABOVE_PROGRESS -> 0.78f
        PROGRESS_BAR -> 0.86f
        BOTTOM_TRANSPORT -> 0.94f
        LEFT_THUMB -> 0.70f
        RIGHT_THUMB -> 0.70f
        else -> 0.50f
    }

    fun defaultXPercent(zoneId: String): Float = when (zoneId) {
        LEFT_THUMB -> 0.02f
        RIGHT_THUMB -> 0.98f
        else -> 0.50f
    }

    fun defaultOrientation(zoneId: String): String = when (zoneId) {
        LEFT_THUMB, RIGHT_THUMB -> "vertical"
        else -> "horizontal"
    }
}

object StudioSliderFunction {
    const val VOLUME = "volume"
    const val BRIGHTNESS = "brightness"
    const val SPEED = "speed"
    const val SEEK = "seek"
    const val AUDIO_SYNC = "audio_sync"
    const val SUB_SYNC = "sub_sync"
    const val VIDEO_ZOOM = "video_zoom"

    fun displayName(fn: String): String = when (fn) {
        VOLUME -> "Volume"
        BRIGHTNESS -> "Brightness"
        SPEED -> "Playback Speed"
        SEEK -> "Seek / Progress"
        AUDIO_SYNC -> "Audio Sync"
        SUB_SYNC -> "Subtitle Sync"
        VIDEO_ZOOM -> "Video Zoom"
        else -> "Volume"
    }
}

object StudioSliderIconPlacement {
    const val NONE = "none"
    const val START = "start"
    const val END = "end"
}

object StudioStepperFunction {
    const val SEEK = "seek"
    const val SUB_SYNC = "sub_sync"
    const val AUDIO_SYNC = "audio_sync"
    const val SPEED = "speed"
    const val VOLUME = "volume"
    const val BRIGHTNESS = "brightness"
    const val FRAME_STEP = "frame_step"
    const val CHAPTER = "chapter"

    fun displayName(fn: String): String = when (fn) {
        SEEK -> "Seek Nudge"
        SUB_SYNC -> "Subtitle Sync"
        AUDIO_SYNC -> "Audio Sync"
        SPEED -> "Speed Stepper"
        VOLUME -> "Volume Stepper"
        BRIGHTNESS -> "Brightness Stepper"
        FRAME_STEP -> "Frame Step (-1f/+1f)"
        CHAPTER -> "Chapter Stepper"
        else -> "Seek Nudge"
    }

    fun defaultStep(fn: String): Float = when (fn) {
        SEEK -> 10f
        SUB_SYNC, AUDIO_SYNC -> 0.1f
        SPEED -> 0.1f
        VOLUME -> 1f
        BRIGHTNESS -> 5f
        else -> 1f
    }
}

/**
 * Token types within the studio ecosystem.
 */
object StudioTokenType {
    const val ACTION = "action"
    const val FURNITURE = "furniture"
    const val SEPARATOR = "separator" // Visual vertical hairline |
    const val SPACER = "spacer"       // Fixed or elastic gap
    const val STOPPER = "stopper"     // Functional spatial boundary barrier wall
    const val RIGID_STOPPER = "rigid_stopper" // Backward-compatible alias for STOPPER
}

/**
 * Coordinate measurement modes for rigid stoppers and anchored spacers.
 */
object StudioBarrierMode {
    const val PERCENT = "percent"   // 0% .. 100% proportional
    const val DP_LEFT = "dp_left"   // Fixed dp from Left edge
    const val DP_RIGHT = "dp_right" // Fixed dp from Right edge
    const val DP_TOP = "dp_top"     // Fixed dp from Top edge (vertical sections)
    const val DP_BOTTOM = "dp_bottom" // Fixed dp from Bottom edge (vertical sections)
}

/**
 * Single mathematical source of truth for resolving a Stopper's physical coordinate in dp.
 * Used identically across CustomStudioChrome, CustomStudioShelves, and StudioPreviewViews.
 */
fun resolveStopperOffsetDp(token: StudioToken, totalWidthDp: Float, fullWidthDp: Float? = null): Float {
    val clampedW = totalWidthDp.coerceAtLeast(0f)
    // Percentage-backed source of truth for cross-device portability
    val pct = token.barrierPercent ?: if (token.barrierMode == StudioBarrierMode.PERCENT) token.barrierValue else null
    if (pct != null) {
        return (clampedW * (pct / 100f)).coerceIn(0f, clampedW)
    }
    return when (token.barrierMode) {
        StudioBarrierMode.DP_LEFT, StudioBarrierMode.DP_TOP -> {
            if (fullWidthDp != null && fullWidthDp > clampedW && clampedW > 0f) {
                // Squeezed: Scale proportionally according to current / original width
                val scale = clampedW / fullWidthDp
                (token.barrierValue * scale).coerceIn(0f, clampedW)
            } else {
                token.barrierValue.coerceIn(0f, clampedW)
            }
        }
        StudioBarrierMode.DP_RIGHT, StudioBarrierMode.DP_BOTTOM -> {
            if (fullWidthDp != null && fullWidthDp > clampedW && clampedW > 0f) {
                val scale = clampedW / fullWidthDp
                (clampedW - (token.barrierValue * scale)).coerceIn(0f, clampedW)
            } else {
                (clampedW - token.barrierValue).coerceIn(0f, clampedW)
            }
        }
        else -> {
            val baseVal = token.stopperOffsetDp ?: token.barrierValue
            if (fullWidthDp != null && fullWidthDp > clampedW && clampedW > 0f) {
                val scale = clampedW / fullWidthDp
                (baseVal * scale).coerceIn(0f, clampedW)
            } else {
                baseVal.coerceIn(0f, clampedW)
            }
        }
    }
}

/**
 * Calculates the minimum physical span (width in horizontal, height in vertical) in dp
 * required to house a compartment's non-stopper tokens at full scale with the given item spacing.
 * Used for physical stopper collision clamping.
 */
fun calculateCompartmentMinSpanDp(
    tokens: List<StudioToken>,
    itemSpacingDp: Float = 8f,
    isVertical: Boolean = false,
    isMasterGlass: Boolean = true,
    totalSpanDp: Float = 800f
): Float {
    val activeTokens = tokens.filter { it.type != StudioTokenType.STOPPER && it.type != StudioTokenType.RIGID_STOPPER }
    if (activeTokens.isEmpty()) return 0f

    var totalSpan = 0f
    var normalGapsTotal = 0f

    activeTokens.forEachIndexed { index, token ->
        totalSpan += if (!isVertical && token.type == StudioTokenType.SPACER && token.spacerMode != StudioSpacerMode.ELASTIC) {
            resolveSpacerWidthDp(token, totalSpanDp)
        } else {
            estimateTokenSpanDp(token, isVertical, isMasterGlass)
        }

        if (index < activeTokens.size - 1) {
            val next = activeTokens[index + 1]
            if (token.type != StudioTokenType.SPACER && token.type != StudioTokenType.SEPARATOR &&
                next.type != StudioTokenType.SPACER && next.type != StudioTokenType.SEPARATOR) {
                val maxD = maxOf(token.effectiveIconSizeDp(false), next.effectiveIconSizeDp(false))
                val growth = (maxD - 22f).coerceAtLeast(0f)
                normalGapsTotal += (itemSpacingDp + growth * 0.15f).coerceAtLeast(itemSpacingDp)
            }
        }
    }

    return totalSpan + normalGapsTotal
}

/**
 * Cascade-clamps stopper offsets (in dp) against physical minimum compartment spans
 * to guarantee no compartment is ever crushed below its required minimum size.
 */
fun clampStopperOffsetsDp(
    stoppers: List<StudioToken>,
    sectionTokens: List<StudioToken>,
    totalSpanDp: Float,
    fullSpanDp: Float? = null,
    itemSpacingDp: Float = 8f,
    isVertical: Boolean = false,
    isMasterGlass: Boolean = true
): List<Float> {
    if (stoppers.isEmpty()) return emptyList()

    val clampedTotal = totalSpanDp.coerceAtLeast(0f)
    val stopperIndices = stoppers.map { sectionTokens.indexOf(it) }
    val rawOffsets = stoppers.map { s ->
        resolveStopperOffsetDp(s, clampedTotal, fullSpanDp)
    }

    val compartmentTokensList = mutableListOf<List<StudioToken>>()
    compartmentTokensList.add(sectionTokens.take(stopperIndices.first()))
    for (i in 0 until stoppers.size - 1) {
        compartmentTokensList.add(sectionTokens.subList(stopperIndices[i] + 1, stopperIndices[i + 1]))
    }
    compartmentTokensList.add(sectionTokens.drop(stopperIndices.last() + 1))

    val minSpans = compartmentTokensList.map {
        calculateCompartmentMinSpanDp(
            tokens = it,
            itemSpacingDp = itemSpacingDp,
            isVertical = isVertical,
            isMasterGlass = isMasterGlass,
            totalSpanDp = clampedTotal
        )
    }

    // 1. Forward Pass (ensure left/top compartments get minSpans[i])
    val clampedOffsets = rawOffsets.toMutableList()
    var runningLeft = 0f
    for (i in clampedOffsets.indices) {
        runningLeft += minSpans[i]
        if (clampedOffsets[i] < runningLeft) {
            clampedOffsets[i] = runningLeft
        }
    }

    // 2. Backward Pass (ensure right/bottom compartments get minSpans[i+1])
    var runningRight = clampedTotal
    for (i in clampedOffsets.indices.reversed()) {
        runningRight -= minSpans[i + 1]
        if (clampedOffsets[i] > runningRight) {
            clampedOffsets[i] = maxOf(runningRight, 0f)
        }
    }

    return clampedOffsets
}

/**
 * Computes the exact [minLimitDp, maxLimitDp] range for editing a single stopper in [sectionTokens],
 * accounting for all compartments and any neighboring stoppers so the stopper locks cleanly.
 */
fun computeStopperEditBoundsDp(
    targetStopperId: String,
    sectionTokens: List<StudioToken>,
    totalSpanDp: Float,
    itemSpacingDp: Float = 8f,
    isVertical: Boolean = false,
    isMasterGlass: Boolean = true
): Pair<Float, Float> {
    val clampedTotal = totalSpanDp.coerceAtLeast(0f)
    val stoppers = sectionTokens.filter { it.type == StudioTokenType.STOPPER || it.type == StudioTokenType.RIGID_STOPPER }
    val targetPos = stoppers.indexOfFirst { it.id == targetStopperId }
    if (targetPos == -1) return 0f to clampedTotal

    val stopperIndices = stoppers.map { sectionTokens.indexOf(it) }
    val compartmentTokensList = mutableListOf<List<StudioToken>>()
    compartmentTokensList.add(sectionTokens.take(stopperIndices.first()))
    for (i in 0 until stoppers.size - 1) {
        compartmentTokensList.add(sectionTokens.subList(stopperIndices[i] + 1, stopperIndices[i + 1]))
    }
    compartmentTokensList.add(sectionTokens.drop(stopperIndices.last() + 1))

    val minSpans = compartmentTokensList.map {
        calculateCompartmentMinSpanDp(
            tokens = it,
            itemSpacingDp = itemSpacingDp,
            isVertical = isVertical,
            isMasterGlass = isMasterGlass,
            totalSpanDp = clampedTotal
        )
    }

    // Minimum coordinate: either sum of all left compartments, or previous stopper's resolved X + gap compartment
    val cumulativeLeftMin = minSpans.take(targetPos + 1).sum()
    val prevStopperMin = if (targetPos > 0) {
        val prevOffset = resolveStopperOffsetDp(stoppers[targetPos - 1], clampedTotal)
        prevOffset + minSpans[targetPos]
    } else 0f
    val minLimitDp = maxOf(cumulativeLeftMin, prevStopperMin).coerceIn(0f, clampedTotal)

    // Maximum coordinate: either totalSpan - sum of all right compartments, or next stopper's resolved X - gap compartment
    val cumulativeRightMax = (clampedTotal - minSpans.drop(targetPos + 1).sum()).coerceAtLeast(minLimitDp)
    val nextStopperMax = if (targetPos < stoppers.size - 1) {
        val nextOffset = resolveStopperOffsetDp(stoppers[targetPos + 1], clampedTotal)
        (nextOffset - minSpans[targetPos + 1]).coerceAtLeast(minLimitDp)
    } else clampedTotal
    val maxLimitDp = minOf(cumulativeRightMax, nextStopperMax).coerceAtLeast(minLimitDp)

    return minLimitDp to maxLimitDp
}

/**
 * Estimates the minimum physical span (width or height in dp) of a single [StudioToken].
 */
fun estimateTokenSpanDp(
    token: StudioToken,
    isVertical: Boolean = false,
    isMasterGlass: Boolean = true
): Float = when (token.type) {
    StudioTokenType.SEPARATOR -> if (isVertical) 2f else token.separatorWidthDp
    StudioTokenType.SPACER -> {
        if (token.spacerMode == StudioSpacerMode.ELASTIC) token.minElasticWidthDp else token.spacerDp
    }
    StudioTokenType.FURNITURE -> when (token.canonicalId) {
        "seek_bar" -> 60f
        "custom_slider" -> {
            val sliderAxis = if (token.sliderLengthMode == "flex") {
                48f
            } else if (isVertical) {
                if (token.sliderOrientation == "vertical") token.sliderLengthDp.coerceIn(2f, 1000f)
                else (token.sliderThicknessDp.coerceIn(2f, 8f) + 16f)
            } else {
                if (token.sliderOrientation == "vertical") 36f
                else token.sliderLengthDp.coerceIn(2f, 1000f)
            }
            val iconExtra = if (token.sliderIconPlacement != StudioSliderIconPlacement.NONE &&
                ((isVertical && token.sliderOrientation == "vertical") || (!isVertical && token.sliderOrientation == "horizontal"))
            ) 28f else 0f
            sliderAxis + iconExtra
        }
        "custom_stepper" -> {
            if (token.stepperButtonMode != "both") {
                36f
            } else if (isVertical) {
                if (token.stepperOrientation == "vertical") 96f else 36f
            } else {
                if (token.stepperOrientation == "vertical") 36f else if (token.stepperShowCenterLabel) 116f else 76f
            }
        }
        "video_title" -> if (isVertical) 40f else 120f
        "time_elapsed", "time_duration", "time_combined" -> if (isVertical) 32f else 64f
        "chapter_pill" -> if (isVertical) 32f else 80f
        else -> 40f
    }
    else -> {
        val base = token.effectiveIconSizeDp(false)
        val effectiveHasPill = when (token.pillContainerMode) {
            StudioPillContainerMode.FRAMELESS -> false
            StudioPillContainerMode.CUSTOM -> true
            else -> if (token.canonicalId == "seek_bar") false else (isMasterGlass && token.hasPill)
        }
        if (effectiveHasPill) base + 14f else base + 10f
    }
}

/**
 * Compression factors for sequential rows when total content exceeds available width.
 * Compresses fixed spacers first (down to a 2dp floor) so buttons keep full physical size.
 */
data class SequentialRowCompression(
    val fixedSpacerScale: Float = 1.0f,
    val gapScale: Float = 1.0f
)

/**
 * Computes [SequentialRowCompression] for a horizontal sequential row within [availableWidthDp].
 */
fun resolveSequentialRowCompression(
    tokens: List<StudioToken>,
    availableWidthDp: Float,
    totalWidthDp: Float,
    itemSpacingDp: Float = 8f,
    isMasterGlass: Boolean = true
): SequentialRowCompression {
    if (!availableWidthDp.isFinite() || availableWidthDp <= 0f) return SequentialRowCompression()
    val activeTokens = tokens.filter { it.type != StudioTokenType.STOPPER && it.type != StudioTokenType.RIGID_STOPPER }
    if (activeTokens.isEmpty()) return SequentialRowCompression()

    var nonFixedItemsWidth = 0f
    var rawFixedSpacersWidth = 0f
    var fixedSpacerCount = 0
    var normalGapsTotal = 0f

    activeTokens.forEachIndexed { index, token ->
        if (token.type == StudioTokenType.SPACER && token.spacerMode != StudioSpacerMode.ELASTIC) {
            rawFixedSpacersWidth += resolveSpacerWidthDp(token, totalWidthDp)
            fixedSpacerCount++
        } else {
            nonFixedItemsWidth += estimateTokenSpanDp(token, isVertical = false, isMasterGlass = isMasterGlass)
        }

        if (index < activeTokens.size - 1) {
            val next = activeTokens[index + 1]
            if (token.type != StudioTokenType.SPACER && token.type != StudioTokenType.SEPARATOR &&
                next.type != StudioTokenType.SPACER && next.type != StudioTokenType.SEPARATOR) {
                val maxD = maxOf(token.effectiveIconSizeDp(false), next.effectiveIconSizeDp(false))
                val growth = (maxD - 22f).coerceAtLeast(0f)
                normalGapsTotal += (itemSpacingDp + growth * 0.15f).coerceAtLeast(itemSpacingDp)
            }
        }
    }

    val totalRequired = nonFixedItemsWidth + normalGapsTotal + rawFixedSpacersWidth
    val deficit = totalRequired - availableWidthDp
    if (deficit <= 0f) return SequentialRowCompression()

    val minFixedSpacersWidth = fixedSpacerCount * 2f
    val compressibleSpacerSpan = (rawFixedSpacersWidth - minFixedSpacersWidth).coerceAtLeast(0f)
    val (fixedSpacerScale, absorbedBySpacers) = if (rawFixedSpacersWidth > 0f && compressibleSpacerSpan > 0f) {
        val targetSpacersWidth = (rawFixedSpacersWidth - deficit).coerceIn(minFixedSpacersWidth, rawFixedSpacersWidth)
        (targetSpacersWidth / rawFixedSpacersWidth).coerceIn(0f, 1f) to (rawFixedSpacersWidth - targetSpacersWidth)
    } else {
        1.0f to 0f
    }

    val remainingDeficit = (deficit - absorbedBySpacers).coerceAtLeast(0f)
    val gapScale = if (remainingDeficit > 0f && normalGapsTotal > 0f) {
        ((normalGapsTotal - remainingDeficit) / normalGapsTotal).coerceIn(0f, 1f)
    } else {
        1.0f
    }

    return SequentialRowCompression(fixedSpacerScale = fixedSpacerScale, gapScale = gapScale)
}

/**
 * Supported icon aesthetic sets in Custom Layout.
 */
/**
 * Visual styles for indicating active toggle states on action tokens.
 */
object StudioActiveIndicator {
    const val NONE = "none"                   // Neutral icon (no icon-level active indicator)
    const val MORPH_FILL = "morph_fill"       // Outline -> Solid Fill (M3 standard)
    const val BASE_DASH = "base_dash"         // 2dp horizontal rounded bar below icon
    const val CORNER_DOT = "corner_dot"       // 4dp illuminated pip at top-right
    const val HALO_RING = "halo_ring"         // Circular accent outline ring / pill border rim
    const val ACCENT_TINT = "accent_tint"     // Glyph tinted in accent color
    const val INVERT = "invert"               // Solid high-contrast fill (accent background, dark icon)
}

/**
 * Per-token override for outer pill container illumination when active.
 */
object StudioPillGlowOverride {
    const val INHERIT = "inherit"             // Follow Pill Designer activeGlowEnabled
    const val ON = "on"                       // Force pill illumination ON when active
    const val OFF = "off"                     // Force pill illumination OFF (calm frosted container)
}

/**
 * Color mode constants for pill glow and active state indicators.
 */
object StudioActiveColorMode {
    const val THEME_ACCENT = "theme_accent"   // Dynamically linked to player's active theme accent
    const val ICE_BLUE = "ice_blue"           // Classic Studio ice blue (#90CAF9)
    const val WHITE = "white"                 // Crisp pure white
    const val AMBER = "amber"                 // Studio amber (#F59E0B / #FFB74D)
    const val RED = "red"                     // Signal red (#FF3B30 / #FF5252)
    const val CUSTOM = "custom"               // Custom hex color
    const val FOLLOW_PILL = "follow_pill"     // Icon indicator inherits pill active color (fallback: theme accent)
}

/**
 * Metadata for a customizable gesture action in the Studio action ecosystem.
 */
data class StudioActionOption(
    val id: String,
    val label: String,
    val description: String = ""
)

/**
 * Action capability registry defining supported Tap and Long-Press actions per tool token.
 */
object StudioActionRegistry {
    fun getTapActions(canonicalId: String): List<StudioActionOption> {
        return when (canonicalId) {
            "subtitles" -> listOf(
                StudioActionOption("default", "Toggle ON / OFF", "Quick toggle subtitles with toast"),
                StudioActionOption("cycle", "Cycle Next Track", "Cycle through available subtitle tracks"),
                StudioActionOption("open_sheet", "Open Track Picker", "Summon bottom sheet to pick or load subtitle"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "quality" -> listOf(
                StudioActionOption("default", "Open Quality Picker", "Open YouTube video quality side panel"),
                StudioActionOption("cycle", "Cycle Next Quality", "Step through available stream resolutions"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "mute" -> listOf(
                StudioActionOption("default", "Toggle Mute", "Mute or unmute audio"),
                StudioActionOption("open_eq", "Open Equalizer", "Jump to audio equalizer"),
                StudioActionOption("open_tracks", "Open Audio Tracks", "Select audio track"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "speed" -> listOf(
                StudioActionOption("default", "Cycle Speed", "Step speed (1x -> 1.25x -> 1.5x -> 2x -> 3x -> 0.5x)"),
                StudioActionOption("toggle_2x", "Toggle 1.0x / 2.0x", "Quick jump between 1.0x and 2.0x speed"),
                StudioActionOption("open_panel", "Open Speed Panel", "Summon speed adjustment slider"),
                StudioActionOption("reset", "Reset to 1.0x", "Instant reset to normal speed"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "cast" -> listOf(
                StudioActionOption("default", "Open Cast Side Panel", "Default 3-dot tools casting page"),
                StudioActionOption("open_dialog", "Open Cast Dialog", "Direct device picker and QR scan dialog"),
                StudioActionOption("toggle_cast", "Toggle / Manage", "Open discovery if idle, manage if active"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "lock" -> listOf(
                StudioActionOption("default", "Lock All Controls", "Lock screen controls with unlock button"),
                StudioActionOption("open_interface", "Open Interface Settings", "Jump to interface & icons menu"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "hw_decoder" -> listOf(
                StudioActionOption("default", "Cycle Decoder", "Step mode (HW -> SW -> HW+)"),
                StudioActionOption("toggle_sw", "Toggle HW / SW", "Quick jump between Hardware and Software decoding"),
                StudioActionOption("open_panel", "Open Decoder Panel", "Summon decoder selection menu"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "aspect_ratio" -> listOf(
                StudioActionOption("default", "Cycle Aspect Ratio", "Step mode (Fit -> Crop -> Stretch -> 100% -> 16:9 -> 4:3 -> 21:9)"),
                StudioActionOption("open_dialog", "Open Aspect Dialog", "Summon aspect ratio & video zoom picker dialog"),
                StudioActionOption("open_panel", "Open Aspect Side Panel", "Open 3-dot tools aspect ratio page"),
                StudioActionOption("toggle_zoom", "Toggle Fit / Crop", "Quick jump between standard Fit and Zoom Crop"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "loop" -> listOf(
                StudioActionOption("default", "Cycle Repeat Mode", "Step mode (Off -> Repeat All -> Repeat One -> Off)"),
                StudioActionOption("toggle_single", "Toggle Repeat One", "Quick toggle repeat current video"),
                StudioActionOption("toggle_all", "Toggle Repeat All", "Quick toggle repeat playlist / folder"),
                StudioActionOption("open_panel", "Open Repeat Panel", "Open 3-dot tools repeat mode page"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "audio_track" -> listOf(
                StudioActionOption("default", "Open Audio Tracks Panel", "Summon 3-dot tools audio tracks and delay page"),
                StudioActionOption("cycle", "Cycle Next Track", "Cycle through available audio tracks with toast"),
                StudioActionOption("open_eq", "Open Audio Equalizer", "Jump directly to 10-band equalizer"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "bookmark" -> listOf(
                StudioActionOption("default", "Add Bookmark", "Open bookmark creator at current timestamp"),
                StudioActionOption("open_list", "Open Bookmarks List", "Open side drawer to browse and seek bookmarks"),
                StudioActionOption("open_panel", "Open Bookmarks Panel", "Open 3-dot tools bookmarks page"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "background_play" -> listOf(
                StudioActionOption("default", "Toggle Background Play", "Enable or disable audio continuing in background"),
                StudioActionOption("open_menu", "Open Audio & Subtitles Menu", "Open 3-dot side panel audio settings"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "pip" -> listOf(
                StudioActionOption("default", "Enter Picture-in-Picture", "Shrink player into system floating PiP window"),
                StudioActionOption("open_menu", "Open Background & PiP Settings", "Open 3-dot side panel background play settings"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "equalizer" -> listOf(
                StudioActionOption("default", "Cycle Next Preset", "Step through audio EQ presets (Flat -> Bass Boost -> Rock -> etc.)"),
                StudioActionOption("open_panel", "Open Equalizer Panel", "Open 10-band audio equalizer page"),
                StudioActionOption("reset_flat", "Reset to Flat", "Reset equalizer gains and preset back to Flat"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "screenshot" -> listOf(
                StudioActionOption("default", "Capture Frame", "Capture video frame with visible subtitles"),
                StudioActionOption("capture_clean", "Capture Clean Video Frame", "Capture pure video frame without subtitles"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "chapters", "chapter_pill" -> listOf(
                StudioActionOption("default", "Toggle Chapters Panel", "Open or close side drawer focused on Chapters tab"),
                StudioActionOption("next_chapter", "Next Chapter", "Jump to next chapter timestamp with toast"),
                StudioActionOption("open_bookmarks", "Open Bookmarks Tab", "Open side drawer focused on Bookmarks tab"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "rotate" -> listOf(
                StudioActionOption("default", "Toggle Screen Orientation", "Switch between Landscape and Portrait orientation"),
                StudioActionOption("open_menu", "Open Video Rotation Menu", "Open side panel video rotation & flip settings"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "video_rotation_flip" -> listOf(
                StudioActionOption("default", "Cycle 90° Video Rotation", "Step stream angle (0° -> 90° -> 180° -> 270° -> 0°)"),
                StudioActionOption("toggle_flip", "Toggle Horizontal Mirror", "Horizontally invert the video stream"),
                StudioActionOption("open_menu", "Open Video Rotation Menu", "Open side panel video rotation & flip settings"),
                StudioActionOption("reset", "Reset Rotation & Flip", "Restore video to 0° normal unmirrored"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "overflow_menu" -> listOf(
                StudioActionOption("default", "Toggle Side Panel", "Open or close 3-dot side panel tools"),
                StudioActionOption("open_interface", "Open Interface Settings", "Open interface icons and layout page"),
                StudioActionOption("open_tools", "Open Tools & More", "Open 4th category tools & extra settings"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "back" -> listOf(
                StudioActionOption("default", "Exit Player", "Navigate back to video browser"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "media_info" -> listOf(
                StudioActionOption("default", "Open Media Info", "Open video format and track details page"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "share" -> listOf(
                StudioActionOption("default", "Share Video File", "Open Android share sheet for current video"),
                StudioActionOption("copy_path", "Copy Video Path", "Copy file path to clipboard with toast"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "dropdown_chevron" -> listOf(
                StudioActionOption("default", "Toggle Quick Panel", "Open or close floating quick actions shelf"),
                StudioActionOption("open_shelf", "Open Quick Panel", "Always open floating quick actions shelf"),
                StudioActionOption("open_tools", "Open Side Panel Tools", "Summon 3-dot tools side panel"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "quick_actions" -> listOf(
                StudioActionOption("default", "Toggle Expand / Collapse", "Slide open or close quick bubbles cluster"),
                StudioActionOption("open_tools", "Open Side Panel Tools", "Summon 3-dot tools side panel"),
                StudioActionOption("open_interface", "Open Interface Settings", "Open interface icons and layout page"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap on expand arrow")
            )
            "play_pause" -> listOf(
                StudioActionOption("default", "Toggle Play / Pause", "Toggle video playback and pause"),
                StudioActionOption("play_only", "Play Only", "Resume playback if paused"),
                StudioActionOption("pause_only", "Pause Only", "Pause playback if playing"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "prev" -> listOf(
                StudioActionOption("default", "Previous Track / Video", "Jump to previous video in queue/folder or chapter"),
                StudioActionOption("prev_folder", "Previous Folder Video", "Skip to previous video in physical folder only"),
                StudioActionOption("seek_start", "Seek to Beginning", "Rewind to 0:00 of current video"),
                StudioActionOption("seek_back_10", "Seek Back 10s", "Quick rewind 10 seconds"),
                StudioActionOption("seek_back_30", "Seek Back 30s", "Quick rewind 30 seconds"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "next" -> listOf(
                StudioActionOption("default", "Next Track / Video", "Jump to next video in queue/folder or chapter"),
                StudioActionOption("next_folder", "Next Folder Video", "Skip to next video in physical folder only"),
                StudioActionOption("seek_fwd_10", "Seek Forward 10s", "Quick skip forward 10 seconds"),
                StudioActionOption("seek_fwd_30", "Seek Forward 30s", "Quick skip forward 30 seconds"),
                StudioActionOption("next_chapter", "Next Chapter", "Jump to next chapter if available"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "seek_back_10" -> listOf(
                StudioActionOption("default", "Seek Back 10s", "Rewind by 10 seconds"),
                StudioActionOption("seek_back_5", "Seek Back 5s", "Rewind by 5 seconds"),
                StudioActionOption("seek_back_15", "Seek Back 15s", "Rewind by 15 seconds"),
                StudioActionOption("seek_back_30", "Seek Back 30s", "Rewind by 30 seconds"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "seek_fwd_10" -> listOf(
                StudioActionOption("default", "Seek Forward 10s", "Forward by 10 seconds"),
                StudioActionOption("seek_fwd_5", "Seek Forward 5s", "Forward by 5 seconds"),
                StudioActionOption("seek_fwd_15", "Seek Forward 15s", "Forward by 15 seconds"),
                StudioActionOption("seek_fwd_30", "Seek Forward 30s", "Forward by 30 seconds"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "shuffle" -> listOf(
                StudioActionOption("default", "Toggle Shuffle Mode", "Turn playlist shuffle ON or OFF"),
                StudioActionOption("open_playback", "Open Playback Menu", "Open playback settings in side panel"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "super_button" -> listOf(
                StudioActionOption("default", "Cycle Aspect Ratio", "Step aspect mode (Fit -> Crop -> Stretch -> 100% -> 16:9 -> 4:3 -> 21:9)"),
                StudioActionOption("cycle_speed", "Cycle Playback Speed", "Step speed (1x -> 1.25x -> 1.5x -> 2x -> 3x -> 0.5x)"),
                StudioActionOption("toggle_flip", "Toggle Video Flip", "Horizontally mirror the video stream"),
                StudioActionOption("open_aspect", "Open Aspect Dialog", "Summon aspect ratio & video zoom picker dialog"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "floating_pin" -> listOf(
                StudioActionOption("default", "Toggle Quick Bubbles", "Expand or collapse quick floating actions bubble cluster"),
                StudioActionOption("open_shelf", "Always Open Shelf", "Slide open quick bubbles shelf"),
                StudioActionOption("open_tools", "Open Tools Menu", "Summon 3-dot side panel tools"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "interface_layout" -> listOf(
                StudioActionOption("default", "Open Interface Settings", "Summon side panel focused on interface & icons page"),
                StudioActionOption("open_menu", "Open Playback Menu", "Open root 3-dot side panel menu"),
                StudioActionOption("open_tools", "Open Tools Menu", "Open 4th category tools & extra settings"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "video_title" -> listOf(
                StudioActionOption("default", "Open Media Info", "Summon video format & metadata details"),
                StudioActionOption("copy_title", "Copy Video Title", "Copy title to clipboard with toast"),
                StudioActionOption("copy_path", "Copy Video Path", "Copy file path to clipboard with toast"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "time_combined" -> listOf(
                StudioActionOption("default", "Toggle Remaining Time", "Flip between total duration and countdown remaining time"),
                StudioActionOption("open_sleep", "Open Sleep Timer", "Summon sleep timer menu in side panel"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "time_elapsed" -> listOf(
                StudioActionOption("default", "Seek to 0:00", "Rewind to the beginning of the video"),
                StudioActionOption("seek_back_10", "Seek Back 10s", "Quick rewind 10 seconds"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            "time_duration" -> listOf(
                StudioActionOption("default", "Toggle Remaining Time", "Flip between total duration and countdown remaining time"),
                StudioActionOption("jump_end", "Jump Close to End", "Seek 10 seconds before video ends"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
            else -> listOf(
                StudioActionOption("default", "Default Action", "Execute standard player action"),
                StudioActionOption("disabled", "Disabled", "Ignore single tap")
            )
        }
    }

    fun getLongPressActions(canonicalId: String): List<StudioActionOption> {
        return when (canonicalId) {
            "subtitles" -> listOf(
                StudioActionOption("default", "Open Subtitles Side Panel", "Default 3-dot subtitles menu"),
                StudioActionOption("open_online", "Search Subtitles Online", "Jump directly to online subtitle search"),
                StudioActionOption("open_picker", "Open Track Picker", "Summon bottom sheet track selector"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "quality" -> listOf(
                StudioActionOption("default", "Reset to 360p", "Switch stream to default 360p quality"),
                StudioActionOption("cycle", "Cycle Next Quality", "Step through available stream resolutions"),
                StudioActionOption("open_panel", "Open Quality Picker", "Open YouTube video quality side panel"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "mute" -> listOf(
                StudioActionOption("default", "Open Audio Tracks Menu", "Default audio tracks side panel"),
                StudioActionOption("open_eq", "Open Audio Equalizer", "Jump directly to equalizer dialog"),
                StudioActionOption("reset_volume", "Reset Volume to 100%", "Restore volume to baseline 100%"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "speed" -> listOf(
                StudioActionOption("default", "Open Speed Side Panel", "Default speed side panel"),
                StudioActionOption("reset", "Reset to 1.0x", "Instant reset to normal speed"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "cast" -> listOf(
                StudioActionOption("default", "Open Cast Side Panel", "Default 3-dot tools casting page"),
                StudioActionOption("open_dialog", "Open Cast Dialog", "Direct device picker and QR scan dialog"),
                StudioActionOption("disconnect", "Manage Active Cast", "Summon active cast disconnect & volume dialog"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "lock" -> listOf(
                StudioActionOption("default", "Open Interface Menu", "Quick navigation to interface settings"),
                StudioActionOption("lock_all", "Lock All Controls", "Long press to lock screen controls"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "hw_decoder" -> listOf(
                StudioActionOption("default", "Open Decoder Panel", "Summon decoder selection menu"),
                StudioActionOption("reset_hw", "Reset to HW", "Instantly reset decoder to standard Hardware (HW)"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "aspect_ratio" -> listOf(
                StudioActionOption("default", "Open Aspect Dialog", "Summon aspect ratio & video zoom picker dialog"),
                StudioActionOption("open_panel", "Open Aspect Side Panel", "Open 3-dot tools aspect ratio page"),
                StudioActionOption("reset_fit", "Reset to Fit", "Instantly reset aspect ratio to standard Fit to screen"),
                StudioActionOption("cycle", "Cycle Aspect Ratio", "Step mode (Fit -> Crop -> Stretch -> 100% -> 16:9 -> 4:3 -> 21:9)"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "loop" -> listOf(
                StudioActionOption("default", "Open Repeat Panel", "Open 3-dot tools repeat mode page"),
                StudioActionOption("reset_off", "Turn Off Repeat", "Instantly turn repeat off"),
                StudioActionOption("cycle", "Cycle Repeat Mode", "Step mode (Off -> Repeat All -> Repeat One -> Off)"),
                StudioActionOption("toggle_single", "Toggle Repeat One", "Quick toggle repeat current video"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "audio_track" -> listOf(
                StudioActionOption("default", "Cycle Next Track", "Cycle through available audio tracks with toast"),
                StudioActionOption("open_panel", "Open Audio Tracks Panel", "Summon 3-dot tools audio tracks and delay page"),
                StudioActionOption("open_eq", "Open Audio Equalizer", "Jump directly to 10-band equalizer"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "bookmark" -> listOf(
                StudioActionOption("default", "Open Bookmarks List", "Open side drawer to browse and seek bookmarks"),
                StudioActionOption("open_add", "Add Bookmark", "Open bookmark creator at current timestamp"),
                StudioActionOption("open_panel", "Open Bookmarks Panel", "Open 3-dot tools bookmarks page"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "background_play" -> listOf(
                StudioActionOption("default", "Open Audio & Subtitles Menu", "Open 3-dot side panel audio settings"),
                StudioActionOption("toggle", "Toggle Background Play", "Enable or disable audio continuing in background"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "pip" -> listOf(
                StudioActionOption("default", "Open Background & PiP Settings", "Open 3-dot side panel background play settings"),
                StudioActionOption("enter_pip", "Enter Picture-in-Picture", "Shrink player into system floating PiP window"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "equalizer" -> listOf(
                StudioActionOption("default", "Open Equalizer Panel", "Open 10-band audio equalizer page"),
                StudioActionOption("reset_flat", "Reset to Flat", "Reset equalizer gains and preset back to Flat"),
                StudioActionOption("cycle", "Cycle Next Preset", "Step through audio EQ presets"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "screenshot" -> listOf(
                StudioActionOption("default", "Capture Clean Video Frame", "Capture pure video frame without subtitles"),
                StudioActionOption("capture", "Capture Frame", "Capture video frame with visible subtitles"),
                StudioActionOption("open_menu", "Open Side Panel", "Open 3-dot side panel tools"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "chapters", "chapter_pill" -> listOf(
                StudioActionOption("default", "Next Chapter", "Jump to next chapter timestamp with toast"),
                StudioActionOption("prev_chapter", "Previous Chapter", "Jump to previous chapter timestamp with toast"),
                StudioActionOption("toggle_panel", "Toggle Chapters Panel", "Open or close side drawer focused on Chapters tab"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "rotate" -> listOf(
                StudioActionOption("default", "Open Video Rotation Menu", "Open side panel video rotation & flip settings"),
                StudioActionOption("toggle_orientation", "Toggle Screen Orientation", "Switch between Landscape and Portrait orientation"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "video_rotation_flip" -> listOf(
                StudioActionOption("default", "Open Video Rotation Menu", "Open side panel video rotation & flip settings"),
                StudioActionOption("reset", "Reset Rotation & Flip", "Restore video to 0° normal unmirrored"),
                StudioActionOption("toggle_flip", "Toggle Horizontal Mirror", "Horizontally invert the video stream"),
                StudioActionOption("cycle_90", "Cycle 90° Video Rotation", "Step stream angle (0° -> 90° -> 180° -> 270° -> 0°)"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "overflow_menu" -> listOf(
                StudioActionOption("default", "Open Interface Settings", "Open interface icons and layout page"),
                StudioActionOption("toggle_menu", "Toggle Side Panel", "Open or close 3-dot side panel tools"),
                StudioActionOption("open_tools", "Open Tools & More", "Open 4th category tools & extra settings"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "back" -> listOf(
                StudioActionOption("default", "Exit Player", "Navigate back to video browser"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "media_info" -> listOf(
                StudioActionOption("default", "Open Media Info", "Open video format and track details page"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "share" -> listOf(
                StudioActionOption("default", "Copy Video Path", "Copy file path to clipboard with toast"),
                StudioActionOption("share_video", "Share Video File", "Open Android share sheet for current video"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "dropdown_chevron" -> listOf(
                StudioActionOption("default", "Open Side Panel Tools", "Summon 3-dot tools side panel"),
                StudioActionOption("toggle_panel", "Toggle Quick Panel", "Open or close floating quick actions shelf"),
                StudioActionOption("open_interface", "Open Interface Settings", "Open interface icons and layout page"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "quick_actions" -> listOf(
                StudioActionOption("default", "Open Side Panel Tools", "Summon 3-dot tools side panel"),
                StudioActionOption("toggle_bubbles", "Toggle Expand / Collapse", "Slide open or close quick bubbles cluster"),
                StudioActionOption("open_interface", "Open Interface Settings", "Open interface icons and layout page"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "play_pause" -> listOf(
                StudioActionOption("default", "Rewind to Beginning", "Seek video back to 0:00"),
                StudioActionOption("open_speed", "Open Playback Speed", "Summon speed menu in side panel"),
                StudioActionOption("toggle_repeat", "Toggle Repeat / Loop", "Cycle through repeat modes"),
                StudioActionOption("open_interface", "Open Interface Settings", "Open interface icons and layout page"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "prev" -> listOf(
                StudioActionOption("default", "Seek to Beginning", "Rewind video to 0:00"),
                StudioActionOption("open_chapters", "Open Chapters / Bookmarks", "Open side panel chapters sheet"),
                StudioActionOption("prev_video", "Previous Video", "Skip to previous video in active queue/folder"),
                StudioActionOption("prev_folder", "Previous Folder Video", "Skip to previous video in physical folder only"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "next" -> listOf(
                StudioActionOption("default", "Next Video in Playlist", "Skip directly to next video file in active queue/folder"),
                StudioActionOption("next_folder", "Next Folder Video", "Skip directly to next video in physical folder only"),
                StudioActionOption("open_chapters", "Open Chapters / Bookmarks", "Open side panel chapters sheet"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "seek_back_10" -> listOf(
                StudioActionOption("default", "Continuous Rewind (30s)", "Fast rewind by 30 seconds"),
                StudioActionOption("seek_start", "Jump to 0:00", "Rewind to start of video"),
                StudioActionOption("open_chapters", "Open Chapters / Bookmarks", "Open side panel chapters sheet"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "seek_fwd_10" -> listOf(
                StudioActionOption("default", "Continuous Forward (30s)", "Fast forward by 30 seconds"),
                StudioActionOption("jump_end", "Jump to End", "Seek close to the end of the video"),
                StudioActionOption("open_chapters", "Open Chapters / Bookmarks", "Open side panel chapters sheet"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "shuffle" -> listOf(
                StudioActionOption("default", "Open Playback Menu", "Summon playback menu in side panel"),
                StudioActionOption("toggle_shuffle", "Toggle Shuffle Mode", "Turn playlist shuffle ON or OFF"),
                StudioActionOption("open_interface", "Open Interface Settings", "Open interface icons and layout page"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "super_button" -> listOf(
                StudioActionOption("default", "Reset Aspect to Fit", "Instantly restore aspect ratio to standard Fit to screen"),
                StudioActionOption("open_aspect", "Open Aspect Dialog", "Summon aspect ratio & video zoom picker dialog"),
                StudioActionOption("open_speed", "Open Speed Panel", "Summon speed adjustment slider"),
                StudioActionOption("toggle_orientation", "Switch Screen Orientation", "Toggle between Landscape and Portrait orientation"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "floating_pin" -> listOf(
                StudioActionOption("default", "Open Interface Settings", "Jump directly to interface & icons layout menu"),
                StudioActionOption("open_tools", "Open Tools Menu", "Open 4th category tools & extra settings"),
                StudioActionOption("toggle_bubbles", "Toggle Quick Bubbles", "Expand or collapse quick floating actions bubble cluster"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "interface_layout" -> listOf(
                StudioActionOption("default", "Open Playback Menu", "Open root 3-dot side panel menu"),
                StudioActionOption("open_tools", "Open Tools Menu", "Open 4th category tools & extra settings"),
                StudioActionOption("open_interface", "Open Interface Settings", "Summon side panel focused on interface & icons page"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "video_title" -> listOf(
                StudioActionOption("default", "Copy Video Title", "Copy title to clipboard with toast"),
                StudioActionOption("copy_path", "Copy Video Path", "Copy file path to clipboard with toast"),
                StudioActionOption("open_media_info", "Open Media Info", "Summon video format & metadata details"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "time_combined" -> listOf(
                StudioActionOption("default", "Open Sleep Timer", "Summon sleep timer menu in side panel"),
                StudioActionOption("toggle_countdown", "Toggle Remaining Time", "Flip between total duration and countdown remaining time"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "time_elapsed" -> listOf(
                StudioActionOption("default", "Seek to 0:00", "Rewind to the beginning of the video"),
                StudioActionOption("open_chapters", "Open Chapters / Bookmarks", "Summon chapters sheet in side panel"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            "time_duration" -> listOf(
                StudioActionOption("default", "Open Sleep Timer", "Summon sleep timer menu in side panel"),
                StudioActionOption("open_chapters", "Open Chapters / Bookmarks", "Summon chapters sheet in side panel"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
            else -> listOf(
                StudioActionOption("default", "Open Side Panel", "Open corresponding side panel"),
                StudioActionOption("disabled", "Disabled", "No long press action")
            )
        }
    }

    fun getSwipeHorizontalActions(actionId: String): List<StudioActionOption> = when (actionId) {
        "super_button" -> listOf(
            StudioActionOption("default", "Speed Shifter (0.5x..2x)", "Elastic notch speed shifter"),
            StudioActionOption("seek", "Scrub Seek", "Seek backward or forward by drag distance"),
            StudioActionOption("volume", "Volume Adjustment", "Adjust volume by horizontal drag"),
            StudioActionOption("disabled", "Disabled", "Ignore horizontal drag")
        )
        else -> emptyList()
    }

    fun getSwipeUpActions(actionId: String): List<StudioActionOption> = when (actionId) {
        "super_button" -> listOf(
            StudioActionOption("default", "Switch Screen Orientation", "Toggle between Landscape and Portrait"),
            StudioActionOption("open_menu", "Open Playback Menu", "Open side panel playback menu"),
            StudioActionOption("open_aspect", "Open Aspect Dialog", "Summon aspect ratio & video zoom picker dialog"),
            StudioActionOption("open_speed", "Open Speed Dialog", "Summon speed adjustment slider"),
            StudioActionOption("disabled", "Disabled", "Ignore swipe up")
        )
        else -> emptyList()
    }

    fun getSwipeDownActions(actionId: String): List<StudioActionOption> = when (actionId) {
        "super_button" -> listOf(
            StudioActionOption("default", "Picture-in-Picture (PiP)", "Minimize playback into PiP floating window"),
            StudioActionOption("back", "Close Video / Back", "Exit player screen"),
            StudioActionOption("toggle_mute", "Toggle Mute", "Mute or unmute audio"),
            StudioActionOption("open_equalizer", "Open Audio Equalizer", "Summon 10-band equalizer sheet"),
            StudioActionOption("lock", "Lock Screen", "Engage screen lock"),
            StudioActionOption("disabled", "Disabled", "Ignore swipe down")
        )
        else -> emptyList()
    }

    fun hasSwipeActions(actionId: String): Boolean = actionId == "super_button"

    fun supportsInactiveIconVariant(canonicalId: String): Boolean {
        return canonicalId in setOf("background_play", "mute", "subtitles")
    }

    fun supportsMorphFill(canonicalId: String): Boolean {
        return canonicalId !in setOf("speed", "hw_decoder", "aspect_ratio", "loop", "audio_track", "video_rotation_flip", "quality")
    }

    fun defaultActiveIndicatorStyle(canonicalId: String, hasEffectivePill: Boolean): String {
        return when {
            hasEffectivePill -> StudioActiveIndicator.NONE
            !supportsMorphFill(canonicalId) -> StudioActiveIndicator.ACCENT_TINT
            else -> StudioActiveIndicator.MORPH_FILL
        }
    }

    fun isStatefulAction(canonicalId: String): Boolean {
        return canonicalId in setOf(
            "subtitles", "mute", "lock", "loop", "speed", "cast",
            "hw_decoder", "background_play", "aspect_ratio", "equalizer", "audio_track", "bookmark", "chapters", "video_rotation_flip", "dropdown_chevron", "quick_actions", "play_pause", "shuffle", "floating_pin", "quality"
        )
    }
}

/**
 * Catalog of tools available to place inside nested compound containers (e.g. Dropdown Chevron & Quick Bubbles).
 */
object StudioNestedToolsCatalog {
    val ALL_AVAILABLE_TOOLS: List<Pair<String, String>> = listOf(
        "rotate" to "Rotate Screen",
        "lock" to "Screen Lock",
        "loop" to "Repeat / Loop",
        "shuffle" to "Shuffle Playlist",
        "speed" to "Playback Speed",
        "mute" to "Mute / Unmute",
        "equalizer" to "Audio Equalizer",
        "pip" to "Picture-in-Picture",
        "background_play" to "Background Play",
        "cast" to "Cast Screen",
        "subtitles" to "Subtitles (CC)",
        "quality" to "Video Quality",
        "hw_decoder" to "HW Decoder",
        "bookmark" to "Bookmarks",
        "chapters" to "Chapters Panel",
        "playlist" to "Playlist & Folder",
        "aspect_ratio" to "Aspect Ratio",
        "screenshot" to "Screenshot",
        "video_rotation_flip" to "Video Rotation & Flip",
        "media_info" to "Media Information",
        "share" to "Share Video",
        "audio_track" to "Audio Track",
        "play_pause" to "Play / Pause",
        "seek_back_10" to "Seek -10s",
        "seek_fwd_10" to "Seek +10s",
        "prev" to "Previous",
        "next" to "Next",
        "super_button" to "Super Button",
        "interface_layout" to "Controls Layout",
        "video_title" to "Video Title",
        "time_elapsed" to "Elapsed Time",
        "time_duration" to "Duration Time",
        "time_combined" to "Timestamp (00:00 / 00:00)",
        "chapter_pill" to "Chapter Pill"
    )

    val DEFAULT_ISLAND_TOOLS: List<String> = listOf("subtitles", "audio_track", "aspect_ratio")

    val DEFAULT_DROPDOWN_TOOLS: List<String> = listOf(
        "rotate", "lock", "loop", "shuffle", "speed", "mute",
        "equalizer", "pip", "background_play", "cast", "subtitles", "hw_decoder", "bookmark"
    )

    val DEFAULT_DROPDOWN_LEFT_TOOLS: List<String> = listOf("rotate", "lock", "aspect_ratio")
    val DEFAULT_DROPDOWN_CENTER_TOOLS: List<String> = listOf("speed", "loop", "pip", "background_play")
    val DEFAULT_DROPDOWN_RIGHT_TOOLS: List<String> = listOf("subtitles", "hw_decoder", "bookmark")

    val DEFAULT_QUICK_BUBBLE_TOOLS: List<String> = listOf(
        "rotate", "loop", "speed", "mute", "equalizer", "pip", "background_play", "bookmark", "chapters"
    )
}

object StudioInactiveIconVariant {
    const val CLEAN = "clean"       // Clean neutral base outline
    const val SLASHED = "slashed"   // Slashed / off-state indicator glyph
}

object StudioIconSet {
    const val MATERIAL_3 = "material3"
    const val PHOSPHOR = "phosphor"
    const val YOUTUBE_CINEMA = "youtube_cinema"
    const val MORPHE_YT = "morphe_yt"
    const val CLASSIC_MX = "classic_mx"
    const val FREEDOM_CANVAS = "freedom_canvas"

    // Legacy IDs preserved for backward compatibility with older JSON presets
    const val FREEDOM = "freedom"
    const val MORPHE = "morphe"

    val ALL_MASTER_SETS = listOf(
        MATERIAL_3,
        PHOSPHOR,
        YOUTUBE_CINEMA,
        MORPHE_YT,
        CLASSIC_MX,
        FREEDOM_CANVAS
    )

    fun normalize(iconSet: String?): String = when (iconSet?.lowercase()) {
        PHOSPHOR -> PHOSPHOR
        YOUTUBE_CINEMA, MORPHE, "youtube", "sharp" -> YOUTUBE_CINEMA
        MORPHE_YT -> MORPHE_YT
        CLASSIC_MX, "classic", "mx" -> CLASSIC_MX
        FREEDOM_CANVAS, "freedom_symbols", "ms" -> FREEDOM_CANVAS
        MATERIAL_3, FREEDOM, "m3", "rounded", null, "" -> MATERIAL_3
        else -> MATERIAL_3
    }

    fun displayName(iconSet: String?): String = when (normalize(iconSet)) {
        PHOSPHOR -> "Phosphor"
        YOUTUBE_CINEMA -> "YouTube Cinema"
        MORPHE_YT -> "Morphe / Original YT"
        CLASSIC_MX -> "Classic / MX"
        FREEDOM_CANVAS -> "Freedom / Symbols"
        else -> "Material 3"
    }

    fun fullDisplayName(iconSet: String?): String = when (normalize(iconSet)) {
        PHOSPHOR -> "Phosphor Precision (Multi-Weight)"
        YOUTUBE_CINEMA -> "YouTube Cinema (Sharp)"
        MORPHE_YT -> "Morphe / Original YouTube"
        CLASSIC_MX -> "Classic / MX Style"
        FREEDOM_CANVAS -> "Freedom Canvas & Symbols"
        else -> "Material 3 (Rounded)"
    }
}

/**
 * Discrete sizing tiers for tokens.
 */
object StudioTokenSize {
    const val S = "S"   // Small (32.dp container, 16.dp icon)
    const val M = "M"   // Standard touch target (40.dp container, 21.dp icon)
    const val L = "L"   // Large (48.dp container, 26.dp icon)
    const val XL = "XL" // Prominent center stage (64.dp container, 34.dp icon)
}

/**
 * Discrete spacer behavior modes.
 */
object StudioSpacerMode {
    const val FIXED = "fixed"     // Discrete fixed dp (8, 16, 24, 32)
    const val ELASTIC = "elastic" // Flexibly absorbs empty space to push neighbors to boundaries
}

/**
 * Bounds calculation mode for dynamic sections.
 */
object StudioBoundsMode {
    const val SAFE_INSETS = "safe_insets"   // Restrict within camera cutout and nav bar padding
    const val EDGE_TO_EDGE = "edge_to_edge" // Full unpadded hardware display canvas (true physical center)
}

/**
 * Expansion directions for an Anchored Spacer corridor.
 */
object StudioSpacerExpand {
    const val EXPAND_RIGHT = "expand_right"   // [ |→ ] Anchor is left edge, expands rightward
    const val EXPAND_CENTER = "expand_center" // [ ←|→ ] Anchor is center, expands symmetrically
    const val EXPAND_LEFT = "expand_left"     // [ ←| ] Anchor is right edge, expands leftward
    const val EXPAND_DOWN = "expand_down"     // [ |↓ ] Anchor is top edge, expands downward (vertical)
    const val EXPAND_UP = "expand_up"         // [ ↑| ] Anchor is bottom edge, expands upward (vertical)
}

/**
 * Resolves the physical width of a Spacer in dp, respecting percentage or fixed dp mode.
 */
fun resolveSpacerWidthDp(token: StudioToken, totalWidthDp: Float): Float {
    if (totalWidthDp.isNaN() || totalWidthDp.isInfinite() || totalWidthDp <= 0f) {
        return token.spacerDp.coerceIn(2f, 1000f)
    }
    val clampedW = totalWidthDp.coerceAtLeast(0f)
    val pct = token.spacerPercent ?: if (token.spacerWidthMode == "percent" || token.spacerWidthMode == StudioBarrierMode.PERCENT) token.spacerDp else null
    if (pct != null) {
        val calculated = clampedW * (pct / 100f)
        val maxCeiling = clampedW.coerceAtLeast(2f)
        return calculated.coerceIn(2f, maxCeiling)
    }
    return token.spacerDp.coerceIn(2f, 1000f)
}

/**
 * Resolves the physical [X1 (start), X2 (end)] corridor coordinates for an Anchored Spacer in dp.
 *
 * @param token The spacer token containing barrierMode/barrierValue (anchor X/Y), spacerDp (width/height),
 *              spacerWidthMode (unit), and spacerExpandDirection.
 * @param totalWidthDp The physical display or section width (or height) in dp.
 * @return Pair of (startDp, endDp) representing the empty corridor boundaries in physical dp from left/top.
 */
fun resolveSpacerCorridor(
    token: StudioToken,
    totalWidthDp: Float,
    fullWidthDp: Float? = null,
    minStartDp: Float = 0f,
    maxEndDp: Float = Float.POSITIVE_INFINITY
): Pair<Float, Float> {
    val clampedW = if (totalWidthDp.isFinite() && totalWidthDp > 0f) totalWidthDp else 0f
    val boundStart = minStartDp.coerceIn(0f, clampedW)
    val boundEnd = if (maxEndDp.isFinite()) maxEndDp.coerceIn(boundStart, clampedW) else clampedW
    val anchorX = resolveStopperOffsetDp(token, clampedW, fullWidthDp)
    val widthDp = if (fullWidthDp != null && fullWidthDp.isFinite() && fullWidthDp > clampedW && clampedW > 0f) {
        resolveSpacerWidthDp(token, clampedW) * (clampedW / fullWidthDp)
    } else {
        resolveSpacerWidthDp(token, clampedW)
    }

    val (startDp, endDp) = when (token.spacerExpandDirection) {
        StudioSpacerExpand.EXPAND_LEFT, StudioSpacerExpand.EXPAND_UP -> {
            // Anchor is right/bottom edge of gap, expands leftward/upward
            (anchorX - widthDp) to anchorX
        }
        StudioSpacerExpand.EXPAND_CENTER -> {
            // Anchor is center of gap, expands symmetrically
            val half = widthDp / 2f
            (anchorX - half) to (anchorX + half)
        }
        else -> {
            // EXPAND_RIGHT / EXPAND_DOWN (default): Anchor is left/top edge of gap, expands rightward/downward
            anchorX to (anchorX + widthDp)
        }
    }
    val safeStart = startDp.coerceIn(boundStart, boundEnd)
    val safeEnd = endDp.coerceIn(safeStart, boundEnd)
    return safeStart to safeEnd
}

/**
 * Physical editing bounds (in dp) for a spacer's anchor position and gap width,
 * ensuring growing a spacer locks at the edge or adjacent tokens instead of crushing other spacers.
 */
data class SpacerEditBounds(
    val minAnchorDp: Float,
    val maxAnchorDp: Float,
    val minWidthDp: Float = 2f,
    val maxWidthDp: Float
)

/**
 * Computes [SpacerEditBounds] for [targetSpacerId] inside [sectionTokens] within [totalSpanDp].
 */
fun computeSpacerEditBoundsDp(
    targetSpacerId: String,
    sectionTokens: List<StudioToken>,
    totalSpanDp: Float,
    itemSpacingDp: Float = 8f,
    isVertical: Boolean = false,
    isMasterGlass: Boolean = true
): SpacerEditBounds {
    val clampedTotal = totalSpanDp.coerceAtLeast(0f)
    val targetIdx = sectionTokens.indexOfFirst { it.id == targetSpacerId }
    if (targetIdx == -1) {
        return SpacerEditBounds(0f, clampedTotal, 2f, clampedTotal.coerceAtLeast(2f))
    }

    val target = sectionTokens[targetIdx]
    val stoppers = sectionTokens.filter { it.type == StudioTokenType.STOPPER || it.type == StudioTokenType.RIGID_STOPPER }
    val stopperOffsets = if (stoppers.isNotEmpty()) {
        clampStopperOffsetsDp(
            stoppers = stoppers,
            sectionTokens = sectionTokens,
            totalSpanDp = clampedTotal,
            itemSpacingDp = itemSpacingDp,
            isVertical = isVertical,
            isMasterGlass = isMasterGlass
        )
    } else emptyList()

    val prevStopperPos = stoppers.indexOfLast { sectionTokens.indexOf(it) < targetIdx }
    val nextStopperPos = stoppers.indexOfFirst { sectionTokens.indexOf(it) > targetIdx }

    val compStartIdx = if (prevStopperPos != -1) sectionTokens.indexOf(stoppers[prevStopperPos]) + 1 else 0
    val compEndIdx = if (nextStopperPos != -1) sectionTokens.indexOf(stoppers[nextStopperPos]) else sectionTokens.size

    val compStartDp = if (prevStopperPos != -1) stopperOffsets[prevStopperPos] else 0f
    val compEndDp = if (nextStopperPos != -1) stopperOffsets[nextStopperPos] else clampedTotal

    val leftTokens = sectionTokens.subList(compStartIdx, targetIdx)
        .filter { it.type != StudioTokenType.STOPPER && it.type != StudioTokenType.RIGID_STOPPER }
    val rightTokens = sectionTokens.subList(targetIdx + 1, compEndIdx)
        .filter { it.type != StudioTokenType.STOPPER && it.type != StudioTokenType.RIGID_STOPPER }

    val minLeftSpan = calculateCompartmentMinSpanDp(
        tokens = leftTokens,
        itemSpacingDp = itemSpacingDp,
        isVertical = isVertical,
        isMasterGlass = isMasterGlass,
        totalSpanDp = clampedTotal
    )
    val minRightSpan = calculateCompartmentMinSpanDp(
        tokens = rightTokens,
        itemSpacingDp = itemSpacingDp,
        isVertical = isVertical,
        isMasterGlass = isMasterGlass,
        totalSpanDp = clampedTotal
    )

    val safeMinStart = (compStartDp + minLeftSpan).coerceIn(compStartDp, compEndDp)
    val safeMaxEnd = (compEndDp - minRightSpan).coerceIn(safeMinStart, compEndDp)

    val minWidthDp = 2f
    if (target.isAnchorAuto) {
        val maxSequentialW = (safeMaxEnd - safeMinStart).coerceAtLeast(minWidthDp)
        return SpacerEditBounds(
            minAnchorDp = safeMinStart,
            maxAnchorDp = safeMaxEnd,
            minWidthDp = minWidthDp,
            maxWidthDp = maxSequentialW
        )
    }

    val currentAnchor = resolveStopperOffsetDp(target, clampedTotal).coerceIn(safeMinStart, safeMaxEnd)
    val maxWidthDp = when (target.spacerExpandDirection) {
        StudioSpacerExpand.EXPAND_LEFT, StudioSpacerExpand.EXPAND_UP -> {
            (currentAnchor - safeMinStart).coerceAtLeast(minWidthDp)
        }
        StudioSpacerExpand.EXPAND_CENTER -> {
            val halfLeft = (currentAnchor - safeMinStart).coerceAtLeast(minWidthDp / 2f)
            val halfRight = (safeMaxEnd - currentAnchor).coerceAtLeast(minWidthDp / 2f)
            (minOf(halfLeft, halfRight) * 2f).coerceAtLeast(minWidthDp)
        }
        else -> {
            // EXPAND_RIGHT / EXPAND_DOWN
            (safeMaxEnd - currentAnchor).coerceAtLeast(minWidthDp)
        }
    }

    return SpacerEditBounds(
        minAnchorDp = safeMinStart,
        maxAnchorDp = safeMaxEnd,
        minWidthDp = minWidthDp,
        maxWidthDp = maxWidthDp
    )
}

/**
 * Calculates the live dynamic anchor position in dp for a token at targetIdx
 * based on preceding tokens in its compartment (Zero Phantom Margin rule).
 */
fun calculateAutoAnchorDp(tokens: List<StudioToken>, targetIdx: Int, totalDimensionDp: Float): Float {
    if (targetIdx <= 0 || tokens.isEmpty()) return 0f
    val safeTargetIdx = targetIdx.coerceIn(0, tokens.size - 1)

    val precedingTokens = tokens.take(safeTargetIdx)
    val lastStopperIdx = precedingTokens.indexOfLast {
        it.type == StudioTokenType.STOPPER || it.type == StudioTokenType.RIGID_STOPPER
    }

    val (compartmentTokens, baseOffset) = if (lastStopperIdx != -1) {
        val stopperToken = precedingTokens[lastStopperIdx]
        val stopperOffset = resolveStopperOffsetDp(stopperToken, totalDimensionDp)
        precedingTokens.drop(lastStopperIdx + 1) to stopperOffset
    } else {
        precedingTokens to 0f
    }

    var currentOffset = baseOffset
    for (i in compartmentTokens.indices) {
        val t = compartmentTokens[i]
        val w = when (t.type) {
            StudioTokenType.SPACER -> resolveSpacerWidthDp(t, totalDimensionDp)
            StudioTokenType.SEPARATOR -> 12f
            StudioTokenType.FURNITURE -> if (t.id == "video_title") 140f else 64f
            else -> when (t.size) {
                StudioTokenSize.S -> 32f
                StudioTokenSize.M -> 40f
                StudioTokenSize.L -> 48f
                StudioTokenSize.XL -> 64f
                else -> 40f
            }
        }
        currentOffset += w

        val nextToken = if (i < compartmentTokens.size - 1) compartmentTokens[i + 1] else tokens[safeTargetIdx]
        if (t.type != StudioTokenType.SPACER && nextToken.type != StudioTokenType.SPACER) {
            currentOffset += 8f
        }
    }
    return currentOffset
}

/**
 * Alignment options for furniture elements such as video title.
 */
object StudioAlignment {
    const val LEFT = "left"
    const val CENTER = "center"
    const val RIGHT = "right"
}

/**
 * Text overflow clipping and fading styles.
 * - ELLIPSIS: Classic three dots (...) truncation (MX Player).
 * - FADE: Smooth alpha gradient edge fade (YouTube modern).
 * - MARQUEE: Continuous horizontal text ticker scroll.
 * - CLIP: Hard edge boundary cut without dots.
 */
object StudioTextOverflow {
    const val ELLIPSIS = "ellipsis"
    const val FADE = "fade"
    const val MARQUEE = "marquee"
    const val CLIP = "clip"
}

/**
 * Theme styles for button pill containers to guarantee contrast across all video scenes.
 */
object StudioPillTheme {
    const val SMOKED_OBSIDIAN = "smoked_obsidian" // High contrast (Black 45% fill + crisp hairline border)
    const val FROSTED_WHITE = "frosted_white"     // Translucent frosted glass (White 12% fill)
    const val HIGH_CONTRAST = "high_contrast"     // Deep OLED Dark (Black 75% fill)
    const val PITCH_BLACK_OLED = "pitch_black_oled" // Pure OLED Black 98%
    const val MIDNIGHT_SLATE = "midnight_slate"   // Deep slate + cyan rim
    const val HAIRLINE_WIREFRAME = "hairline_wireframe" // 100% transparent center + 1.0dp rim
    const val CUSTOM = "custom"                   // Parametric user color & opacity

    // Legit Reference Presets (from HTML Galleries)
    const val LEGIT_APPLE_DEFAULT = "legit_apple_default"
    const val LEGIT_APPLE_DARK = "legit_apple_dark"
    const val LEGIT_APPLE_LIGHT = "legit_apple_light"
    const val LEGIT_APPLE_THICK = "legit_apple_thick"
    const val LEGIT_APPLE_THIN = "legit_apple_thin"
    const val LEGIT_APPLE_LIQUID = "legit_apple_liquid"
    const val LEGIT_ANDROID_SCRIM = "legit_android_scrim"
    const val LEGIT_ANDROID_OUTLINE = "legit_android_outline"
    const val LEGIT_ANDROID_SOFT_SCRIM = "legit_android_soft_scrim"
    const val LEGIT_ANDROID_FROST_DARK = "legit_android_frost_dark"
    const val LEGIT_ANDROID_FROST_LIGHT = "legit_android_frost_light"
    const val LEGIT_ANDROID_ONEUI = "legit_android_oneui"
    const val LEGIT_ANDROID_M3_TONAL = "legit_android_m3_tonal"
    const val LEGIT_ANDROID_M3_EFAB = "legit_android_m3_efab"
    const val LEGIT_ANDROID_M3_TOOLBAR = "legit_android_m3_toolbar"
}

/**
 * Container rendering mode for individual tokens.
 */
object StudioPillContainerMode {
    const val INHERIT = "inherit"     // Inherits global layout pill theme (default)
    const val FRAMELESS = "frameless" // Bare floating icon (hasPill = false)
    const val CUSTOM = "custom"       // Uses dedicated customPillSpec
}

/**
 * Headless, serializable specification for fine-tuned pill optics and floating geometry.
 */
@Serializable
data class StudioPillSpec(
    val recipe: String = "custom",
    val shape: String = "stadium",           // "stadium", "circle", "squircle", "rounded_rect"
    val heightDp: Float? = 36f,
    val widthDp: Float? = null,
    val widthPercent: Float? = null,
    val paddingHDp: Float = 12f,
    val paddingVDp: Float = 6f,
    val cornerRadiusDp: Float = 18f,
    val contentSpacingDp: Float = 5f,
    val discMarginDp: Float = 7f,
    // Depth & Shadow
    val shadowElevationDp: Float = 4f,
    val shadowBlurDp: Float = 10f,
    val shadowAlpha: Float = 0.35f,
    val shadowOffsetYDp: Float = 2f,
    // Optics & Glass
    val isFrostedGlass: Boolean = true,
    val blurRadiusDp: Float = 18f,
    val saturationBoost: Float = 1.35f,
    val acrylicGrainAlpha: Float = 0.0f,     // Procedural micro-grain texture (0f..0.15f)
    // Surface & Rim
    val fillColorHex: String = "#1C1C1E",
    val bgTopAlpha: Float = 0.50f,
    val bgBottomAlpha: Float = 0.40f,
    val contentColorHex: String? = null,     // null = auto-contrast; or explicit hex (#111111, #FFFFFF)
    val borderColorHex: String = "#FFFFFF",
    val borderWidthDp: Float = 0.75f,
    val borderTopAlpha: Float = 0.28f,
    val borderBottomAlpha: Float = 0.10f,
    // Active State
    val activeGlowEnabled: Boolean = true,
    val activeColorMode: String = StudioActiveColorMode.THEME_ACCENT,
    val activeColorHex: String? = null,
    val activeFillAlpha: Float = 0.35f,
    val activeBorderAlpha: Float = 0.70f,
    val activeGlowRadiusDp: Float = 6f,
    // Tactile
    val pressScale: Float = 0.95f,
    val hapticFeedbackType: String = "tick"
)

/**
 * An individual token placed inside a spatial section.
 */
@Serializable
data class StudioToken(
    val id: String,
    val type: String = StudioTokenType.ACTION,
    val label: String = "",
    val size: String = StudioTokenSize.M,
    val sizeDp: Float? = null,
    val horizontalOffsetDp: Float = 0f,
    val fontSizeSp: Float? = null,
    val fontWeightTier: String = "normal",
    val maxLines: Int = 1,
    val maxTextWidthDp: Float? = null,
    val maxTextWidthPercent: Float? = null, // Percentage-backed maximum text width for cross-device portability
    val spacerMode: String = StudioSpacerMode.FIXED,
    val spacerDp: Float = 16f,
    val spacerWidthMode: String = "dp", // "dp" or "percent"
    val spacerExpandDirection: String = StudioSpacerExpand.EXPAND_RIGHT,
    val minElasticWidthDp: Float = 2f,
    val alignment: String = StudioAlignment.LEFT,
    val barrierMode: String = StudioBarrierMode.DP_LEFT,
    val barrierValue: Float = 50f,
    val barrierPercent: Float? = null,
    val spacerPercent: Float? = null,
    val stopperOffsetDp: Float? = null,
    val isLocked: Boolean = false,
    val hasPill: Boolean = true,
    val isAnchorAuto: Boolean = true,
    val customPillFillHex: String? = null, // Optional token-level override
    val dropdownYOffsetDp: Float = 0f, // Vertical offset for dropdown quick actions panel
    val dropdownYOffsetPercent: Float? = null, // Percentage-backed vertical offset for cross-device portability
    val separatorHeightDp: Float = 24f,
    val separatorWidthDp: Float = 1.5f,
    val separatorAlpha: Float = 0.35f,
    val separatorColorMode: String = "white", // "white", "accent", "muted"
    val activeIndicatorStyle: String = StudioActiveIndicator.MORPH_FILL,
    val activeIndicatorColor: String = "accent", // "accent", "white", "amber", "red", "custom", "follow_pill"
    val activeIndicatorColorHex: String? = null, // Custom hex when activeIndicatorColor == "custom"
    val pillGlowOverride: String = StudioPillGlowOverride.INHERIT, // "inherit" | "on" | "off"
    val pillActiveColorMode: String? = null, // null = follow Pill Designer activeColorMode
    val pillActiveColorHex: String? = null, // Custom hex when pillActiveColorMode == "custom"
    val tapActionId: String? = null,
    val longPressActionId: String? = null,
    val isSimulatingActive: Boolean = false,
    val qualityDisplayMode: String = "numbers", // "numbers" (1080/720/480/360) or "tier" (4K/FHD/HD/SD)
    val inactiveIconVariant: String = StudioInactiveIconVariant.CLEAN,
    val baseId: String = "", // Canonical action/semantic catalog ID
    val nestedTokenIds: List<String> = emptyList(), // Configured nested tool IDs for compound tokens
    val dropdownLeftTokenIds: List<String> = emptyList(), // Left bunch tools for dropdown_chevron
    val dropdownCenterTokenIds: List<String> = emptyList(), // Center bunch tools for dropdown_chevron
    val dropdownRightTokenIds: List<String> = emptyList(), // Right bunch tools for dropdown_chevron
    val leadTokenId: String? = null, // Lead tool shown in collapsed capsule for quick_actions
    val fontColorMode: String = "white", // "white", "accent", "amber", "muted", "cyan"
    val isMonospace: Boolean = false,
    val iconVariant: String? = null,
    val iconWeight: String? = null,
    val iconScalePercent: Float? = null, // Manual scale override percentage (null = Auto-Normalized 100%)
    val swipeHorizontalActionId: String? = null,
    val swipeUpActionId: String? = null,
    val swipeDownActionId: String? = null,
    val textOverflowStyle: String = StudioTextOverflow.ELLIPSIS,
    val islandCornerRadiusDp: Float? = null, // Corner radius in dp (0dp = sharp squarish to 32dp = full pill)
    val islandPaddingHDp: Float? = null,     // Horizontal padding inside the island (default 8dp)
    val islandPaddingVDp: Float? = null,     // Vertical padding inside the island (default 4dp)
    val islandSpacingDp: Float? = null,      // Gap between child icons (default 4dp)
    val islandBgAlpha: Float? = null,        // Custom background opacity for the island (0.0f to 1.0f)
    val islandBorderAlpha: Float? = null,    // Custom border opacity for the island (0.0f to 1.0f)
    val islandBorderWidthDp: Float? = null,  // Border stroke width in dp (default 0.75dp)
    val islandThemeMode: String = "inherit", // "inherit" | "custom"
    val islandFrostedGlass: Boolean = false, // Frosted glass acrylic effect
    val nestedTokens: List<StudioToken> = emptyList(), // Full rich tokens inside compound island
    val pillContainerMode: String = StudioPillContainerMode.INHERIT, // "inherit" | "frameless" | "custom"
    val customPillSpec: StudioPillSpec? = null, // Granular custom pill specification when pillContainerMode == "custom"
    val companionSizeDp: Float? = null, // Secondary/companion element size in dp (e.g. arrow for quick_actions, shelf tools for dropdown_chevron)
    val companionPillMode: String = StudioPillContainerMode.INHERIT, // "inherit" | "frameless" | "custom"
    val companionPillSpec: StudioPillSpec? = null, // Granular custom pill specification for companion element
    val companionIconVariant: String? = null, // Optional icon override for companion element (e.g. quick_actions arrow)
    val companionIconWeight: String? = null, // Optional Phosphor weight override for companion element
    val companionIconScalePercent: Float? = null, // Optional optical scale override for companion element
    // Full per-tool StudioToken configurations for Dropdown Chevron 3-island tools
    val dropdownLeftTokens: List<StudioToken> = emptyList(),
    val dropdownCenterTokens: List<StudioToken> = emptyList(),
    val dropdownRightTokens: List<StudioToken> = emptyList(),
    // Custom Control Slider fields
    val sliderFunction: String = StudioSliderFunction.VOLUME,
    val sliderOrientation: String = "horizontal", // "horizontal" | "vertical"
    val sliderLengthMode: String = "fixed", // "fixed" | "flex"
    val sliderLengthDp: Float = 120f, // 2dp .. 1000dp
    val sliderThicknessDp: Float = 4f, // 2dp .. 8dp
    val sliderColorHex: String? = null, // Active fill color (null = theme accent)
    val sliderTrackColorHex: String? = null, // Unfilled track color (null = 28% white)
    val sliderIconPlacement: String = StudioSliderIconPlacement.START, // "none" | "start" | "end"
    val sliderIconMode: String = "auto", // "auto" | "custom"
    val sliderShowValue: Boolean = false,
    val sliderShowTooltip: Boolean = false,
    val sliderIconTapBonus: Boolean = true,
    // Custom Stepper / Nudge Pill fields
    val stepperFunction: String = StudioStepperFunction.SEEK,
    val stepperOrientation: String = "horizontal", // "horizontal" | "vertical"
    val stepperButtonMode: String = "both", // "both" | "minus_only" | "plus_only"
    val stepperStepSize: Float? = null, // null = smart default for function
    val stepperShowCenterLabel: Boolean = true,
    val stepperCenterTapBonus: Boolean = true,
    val stepperHoldToRepeat: Boolean = true,
    val stepperColorHex: String? = null // null = theme accent
) {
    val isPillVisible: Boolean
        get() = when (pillContainerMode) {
            StudioPillContainerMode.FRAMELESS -> false
            StudioPillContainerMode.CUSTOM -> true
            else -> if (canonicalId == "seek_bar") false else hasPill
        }

    val isCompanionPillVisible: Boolean
        get() = when (companionPillMode) {
            StudioPillContainerMode.FRAMELESS -> false
            StudioPillContainerMode.CUSTOM -> true
            else -> hasPill
        }
    val canonicalId: String
        get() {
            if (baseId.isNotBlank()) return baseId
            if (id in KNOWN_STUDIO_TOKEN_IDS) return id
            val matched = KNOWN_STUDIO_TOKEN_IDS.filter { id.startsWith("${it}_") }.maxByOrNull { it.length }
            return matched ?: id.substringBefore('_')
        }

    val effectiveFontSizeSp: Float
        get() = fontSizeSp ?: 14f

    fun effectiveIconSizeDp(isHero: Boolean = false): Float {
        if (sizeDp != null) return sizeDp
        return if (isHero) {
            when (size) {
                StudioTokenSize.S -> 24f
                StudioTokenSize.L -> 44f
                StudioTokenSize.XL -> 54f
                else -> 34f
            }
        } else {
            when (size) {
                StudioTokenSize.S -> 18f
                StudioTokenSize.L -> 28f
                StudioTokenSize.XL -> 36f
                else -> 22f
            }
        }
    }

    fun effectiveCompanionSizeDp(isHero: Boolean = false): Float {
        if (companionSizeDp != null) return companionSizeDp
        return when (canonicalId) {
            "quick_actions" -> (effectiveIconSizeDp(isHero) * 0.85f).coerceAtLeast(10f)
            "dropdown_chevron" -> effectiveIconSizeDp(isHero)
            else -> effectiveIconSizeDp(isHero)
        }
    }

    /**
     * Resolves tools assigned to the 3 distinct horizontal islands for dropdown_chevron.
     * Backwards compatible: if islands are unconfigured but legacy nestedTokenIds is present,
     * partitions them semantically across the 3 islands.
     */
    fun resolveDropdownIslands(): Triple<List<String>, List<String>, List<String>> {
        if (dropdownLeftTokenIds.isNotEmpty() || dropdownCenterTokenIds.isNotEmpty() || dropdownRightTokenIds.isNotEmpty()) {
            return Triple(dropdownLeftTokenIds, dropdownCenterTokenIds, dropdownRightTokenIds)
        }
        if (nestedTokenIds.isNotEmpty()) {
            val leftSet = setOf("rotate", "lock", "aspect_ratio", "video_rotation_flip", "screenshot")
            val centerSet = setOf("speed", "loop", "shuffle", "mute", "equalizer", "pip", "background_play")
            val rightSet = setOf("cast", "subtitles", "hw_decoder", "bookmark", "chapters", "media_info", "share")
            val left = nestedTokenIds.filter { it in leftSet }
            val center = nestedTokenIds.filter { it in centerSet }
            val right = nestedTokenIds.filter { it in rightSet }
            return Triple(left, center, right)
        }
        return Triple(
            StudioNestedToolsCatalog.DEFAULT_DROPDOWN_LEFT_TOOLS,
            StudioNestedToolsCatalog.DEFAULT_DROPDOWN_CENTER_TOOLS,
            StudioNestedToolsCatalog.DEFAULT_DROPDOWN_RIGHT_TOOLS
        )
    }

    fun resolveIslandCornerRadiusDp(): Float = islandCornerRadiusDp ?: 20f
    fun resolveIslandPaddingHDp(): Float = islandPaddingHDp ?: 8f
    fun resolveIslandPaddingVDp(): Float = islandPaddingVDp ?: 4f
    fun resolveIslandSpacingDp(): Float = islandSpacingDp ?: 4f
    fun resolveIslandBgAlpha(): Float = islandBgAlpha ?: 0.40f
    fun resolveIslandBorderAlpha(): Float = islandBorderAlpha ?: 0.50f
    fun resolveIslandBorderWidthDp(): Float = islandBorderWidthDp ?: 0.75f

    fun resolveInnerTokens(): List<StudioToken> {
        if (nestedTokens.isNotEmpty()) return nestedTokens
        if (nestedTokenIds.isNotEmpty()) return nestedTokenIds.map { StudioToken(it, hasPill = false) }
        return StudioNestedToolsCatalog.DEFAULT_ISLAND_TOOLS.map { StudioToken(it, hasPill = false) }
    }

    /**
     * Resolves full per-tool [StudioToken] models for each Dropdown Chevron island (Left, Center, Right),
     * merging ordered IDs with any customized token definitions stored in [dropdownLeftTokens],
     * [dropdownCenterTokens], and [dropdownRightTokens].
     */
    fun resolveDropdownIslandTokenModels(): Triple<List<StudioToken>, List<StudioToken>, List<StudioToken>> {
        val (leftIds, centerIds, rightIds) = resolveDropdownIslands()
        fun mapIsland(ids: List<String>, stored: List<StudioToken>): List<StudioToken> {
            val byId = stored.associateBy { it.canonicalId }
            return ids.map { id ->
                byId[id] ?: StudioToken(
                    id = id,
                    baseId = id,
                    size = size,
                    sizeDp = companionSizeDp ?: sizeDp,
                    hasPill = isCompanionPillVisible,
                    activeIndicatorStyle = StudioActionRegistry.defaultActiveIndicatorStyle(id, isCompanionPillVisible)
                )
            }
        }
        return Triple(
            mapIsland(leftIds, dropdownLeftTokens),
            mapIsland(centerIds, dropdownCenterTokens),
            mapIsland(rightIds, dropdownRightTokens)
        )
    }

    fun withDropdownIslands(
        left: List<StudioToken>,
        center: List<StudioToken>,
        right: List<StudioToken>
    ): StudioToken {
        val leftIds = left.map { it.canonicalId }
        val centerIds = center.map { it.canonicalId }
        val rightIds = right.map { it.canonicalId }
        return copy(
            dropdownLeftTokenIds = leftIds,
            dropdownCenterTokenIds = centerIds,
            dropdownRightTokenIds = rightIds,
            dropdownLeftTokens = left,
            dropdownCenterTokens = center,
            dropdownRightTokens = right,
            nestedTokenIds = leftIds + centerIds + rightIds
        )
    }

    /**
     * Resolves full per-tool [StudioToken] models for Quick Actions Bubbles (`quick_actions`),
     * merging ordered IDs with any customized token definitions stored in [nestedTokens].
     */
    fun resolveQuickBubbleTokens(): List<StudioToken> {
        val ids = if (nestedTokenIds.isNotEmpty()) {
            nestedTokenIds
        } else {
            StudioNestedToolsCatalog.DEFAULT_QUICK_BUBBLE_TOOLS
        }
        val byId = nestedTokens.associateBy { it.canonicalId }
        return ids.map { id ->
            byId[id] ?: StudioToken(
                id = id,
                baseId = id,
                size = size,
                sizeDp = sizeDp,
                hasPill = hasPill,
                activeIndicatorStyle = StudioActionRegistry.defaultActiveIndicatorStyle(id, isPillVisible)
            )
        }
    }

    fun withQuickBubbleTokens(tools: List<StudioToken>): StudioToken {
        return copy(
            nestedTokenIds = tools.map { it.canonicalId },
            nestedTokens = tools
        )
    }

    /**
     * Resolves the virtual [StudioToken] representing Quick Actions' Lead Collapsed tool.
     */
    fun resolveQuickLeadToken(): StudioToken {
        val leadId = leadTokenId ?: "rotate"
        val custom = nestedTokens.firstOrNull { it.canonicalId == leadId }
        return custom ?: StudioToken(
            id = leadId,
            baseId = leadId,
            size = size,
            sizeDp = sizeDp,
            hasPill = hasPill,
            activeIndicatorStyle = StudioActionRegistry.defaultActiveIndicatorStyle(leadId, isPillVisible)
        )
    }

    /**
     * Resolves the virtual [StudioToken] representing Quick Actions' Expand/Collapse chevron arrow.
     */
    fun resolveCompanionArrowToken(): StudioToken {
        return StudioToken(
            id = "dropdown_chevron",
            baseId = "dropdown_chevron",
            size = size,
            sizeDp = effectiveCompanionSizeDp(),
            hasPill = isCompanionPillVisible,
            pillContainerMode = companionPillMode,
            customPillSpec = companionPillSpec,
            iconVariant = companionIconVariant,
            iconWeight = companionIconWeight,
            iconScalePercent = companionIconScalePercent
        )
    }

    fun hasCustomIconOverride(): Boolean {
        val selfCustom = (!iconVariant.isNullOrBlank() && iconVariant != "default") ||
            iconWeight != null ||
            iconScalePercent != null
        val companionCustom = (!companionIconVariant.isNullOrBlank() && companionIconVariant != "default") ||
            companionIconWeight != null ||
            companionIconScalePercent != null
        val nestedCustom = nestedTokens.any { it.hasCustomIconOverride() } ||
            dropdownLeftTokens.any { it.hasCustomIconOverride() } ||
            dropdownCenterTokens.any { it.hasCustomIconOverride() } ||
            dropdownRightTokens.any { it.hasCustomIconOverride() }
        return selfCustom || companionCustom || nestedCustom
    }

    fun withoutCustomIconOverrides(): StudioToken {
        return copy(
            iconVariant = null,
            iconWeight = null,
            iconScalePercent = null,
            companionIconVariant = null,
            companionIconWeight = null,
            companionIconScalePercent = null,
            nestedTokens = nestedTokens.map { it.withoutCustomIconOverrides() },
            dropdownLeftTokens = dropdownLeftTokens.map { it.withoutCustomIconOverrides() },
            dropdownCenterTokens = dropdownCenterTokens.map { it.withoutCustomIconOverrides() },
            dropdownRightTokens = dropdownRightTokens.map { it.withoutCustomIconOverrides() }
        )
    }

    companion object {
        val KNOWN_STUDIO_TOKEN_IDS: Set<String> = setOf(
            "back", "video_title", "chapter_pill", "chapters", "super_button",
            "interface_layout", "media_info", "share", "hw_decoder", "cast",
            "subtitles", "bookmark", "audio_track", "screenshot", "equalizer",
            "aspect_ratio", "lock", "rotate", "video_rotation_flip", "pip",
            "background_play", "dropdown_chevron", "quick_actions", "overflow_menu",
            "seek_bar", "custom_slider", "custom_stepper", "time_elapsed", "time_duration", "time_combined",
            "play_pause", "prev", "next", "seek_back_10", "seek_fwd_10",
            "shuffle", "loop", "speed", "mute", "island_container",
            "separator", "spacer_fixed", "spacer_elastic", "stopper",
            "scrim_youtube", "scrim_top", "scrim_bottom"
        )
    }
}

/**
 * Dynamic modular section that can be positioned freely across the player canvas.
 */
@Serializable
data class StudioSection(
    val id: String,                         // e.g. "top_header", "tool_shelf", "custom_row_1"
    val title: String,                      // "Top Header", "Playback Controls", etc.
    val orientation: String = "horizontal",  // "horizontal" | "vertical"
    val yPercent: Float = 0.0f,             // 0.0 (top) .. 1.0 (bottom)
    val xPercent: Float = 0.5f,             // 0.0 (left) .. 1.0 (right)
    val zIndex: Float = 0.0f,               // Stacking order for overlaps
    val tokens: List<StudioToken> = emptyList(),
    val yOffsetDp: Float = 0.0f,            // Direct vertical dp offset from baseline (Approach A: 2dp steps)
    val itemSpacingDp: Float = 8.0f,        // Customizable distance between icons (default 8dp)
    val boundsMode: String = StudioBoundsMode.SAFE_INSETS // "safe_insets" | "edge_to_edge"
)

/**
 * Parametric shadow paper (scrim) providing contrast behind controls.
 */
@Serializable
data class StudioScrim(
    val id: String,                         // e.g. "scrim_top", "scrim_bottom"
    val name: String = "Top Scrim",         // Display name
    val yPercent: Float = 0.0f,             // 0.0 (top) .. 1.0 (bottom)
    val xPercent: Float = 0.5f,             // 0.0 (left) .. 1.0 (right)
    val widthPercent: Float = 100f,         // 10f .. 100f
    val heightDp: Float = 88f,              // 20f .. 240f
    val heightPercent: Float? = null,       // 10f .. 75f (normalized viewport height percentage for cross-device portability)
    val colorHex: String = "#000000",       // Tint color hex
    val opacity: Float = 0.75f,             // 0.0f .. 1.0f
    val diffusion: String = "uniform",      // "uniform" | "feathered" | "linear"
    val blurRadiusDp: Float = 0f,          // 0f .. 24f frosted blur
    val cornerRadiusDp: Float = 0f         // 0f .. 28f
)

/**
 * Resolves the physical height in dp of this scrim against the provided or active screen/canvas height.
 * Prioritizes percentage-based height (heightPercent) for portable cross-device responsiveness,
 * with fallback to heightDp for legacy configurations.
 */
fun StudioScrim.resolveHeightDp(screenHeightDp: Float = 390f): Float {
    val safeScreenHeight = screenHeightDp.coerceAtLeast(240f)
    return if (heightPercent != null) {
        (safeScreenHeight * (heightPercent / 100f)).coerceIn(20f, safeScreenHeight * 0.85f)
    } else {
        heightDp.coerceIn(20f, safeScreenHeight * 0.85f)
    }
}

/**
 * Persistent configuration representing the user's custom layout.
 * Supports dynamic modular sections and parametric shadow paper scrims.
 */
@Serializable
data class StudioLayoutConfig(
    val iconSet: String = StudioIconSet.MATERIAL_3,
    val headerButtonStyle: String = "glass", // "glass" | "frameless"
    val pillTheme: String = StudioPillTheme.SMOKED_OBSIDIAN,
    val customPillColorHex: String = "#000000",
    val customPillOpacity: Float = 0.45f,
    val masterPillSpec: StudioPillSpec? = null,
    val progressBarStyle: String = "youtube",
    val progressBarThickness: String = "medium",
    val progressBarColorHex: String = "default",
    val progressBarPinStyle: String = "auto",
    val progressBarPinSize: String = "auto",
    val progressBarPinExcitedSize: String = "auto",
    val progressBarPinColorHex: String = "auto",
    val progressBarCapsuleHousing: String = "frosted_dark",
    val sections: List<StudioSection> = emptyList(),
    val scrims: List<StudioScrim> = emptyList(),
    val enableTextShadow: Boolean = true,
    val enableIconShadow: Boolean = true,

    // Atmosphere: Ambient Glow / Bias Light (Landscape-only, independent of playerAccent)
    val ambientGlowEnabled: Boolean = false,
    val ambientGlowMode: String = "cool_cinema", // "cool_cinema", "cinema_warm", "cinema_daylight", "custom"
    val ambientGlowColorHex: String = "#4FC3F7",
    val ambientGlowIntensity: Float = 0.25f, // 0.05f .. 0.60f
    val ambientGlowSpreadDp: Float = 60f, // 20f .. 140f
    val ambientGlowTarget: String = "sides", // "sides" (left & right pillarbox) | "letterbox" (top & bottom) | "perimeter" (all edges)
    val ambientGlowVisibility: String = "always", // "always" | "controls_only" | "playback_only"

    // --- 28 Complete Playback Experience Settings ---
    val controlsTimeoutSeconds: Int = 3,
    val controlsAnimation: String = "fade",
    val showStatusBarInPlayer: Boolean = true,
    val showNavBarInPlayer: Boolean = true,
    val transparentStatusBarInLandscape: Boolean = false,
    val transparentNavBarInLandscape: Boolean = false,
    val defaultAspectMode: String = "FIT",
    val enableChaptersInSeekbar: Boolean = true,
    val enableSeekbarThumbnailPreview: Boolean = true,
    val enableSeekbarFilmstripGallery: Boolean = false,
    val filmstripStyle: String = "cards",
    val scrubbingEngine: String = "mpv",
    val mpvSeekPrecision: String = "fast",
    val tapToSeek: Boolean = true,
    val enableFineScrubbing: Boolean = true,
    val swipeOverlayStyle: String = "vertical_default",
    val swipeOverlayContainerMode: String = "default", // "default" | "studio_pill" | "frameless"
    val enableSeekSwipe: Boolean = true,
    val enableVolumeSwipe: Boolean = true,
    val customVolumeColorHex: String = "",
    val enableBrightnessSwipe: Boolean = true,
    val customBrightnessColorHex: String = "",
    val enableSpeedSwipe: Boolean = false,
    val doubleTapSeekSeconds: Int = 5,
    val doubleTapSeekAnimation: Boolean = true,
    val doubleTapCenterPlayPause: Boolean = true,
    val pressHoldSpeed: Float = 2.0f,
    val pressHold2x: Boolean = true,
    val hapticFeedback: Boolean = false,
    val hapticSeek: Boolean = false,
    val hapticSeekbar: Boolean = false,
    val hapticVolumeBrightness: Boolean = false,
    val hapticLock: Boolean = false,
    val autoPlayNext: Boolean = true,
    val subtitlesEnabledByDefault: Boolean = true,
    val defaultSubtitleLanguage: String = "auto",
    val subtitleFontSize: Int = 40,
    val subtitleTextColor: String = "#FFFFFF",
    val subtitleBackgroundOpacity: Int = 32,
    val subtitleBoxStyle: String = "pill",
    val subtitlePillRadiusPercent: Int = 20,
    val subtitleBold: Boolean = false,
    val subtitleBorderEnabled: Boolean = true,
    val subtitleBorderSize: Int = 3,
    val subtitleShadowEnabled: Boolean = true,
    val subtitleAlignment: String = "center",
    val subtitleScale: Float = 1.0f,
    val subtitleFitToVideo: Boolean = true,
    val subtitleAssOverride: String = "force",
    val subtitleEncoding: String = "auto",
    val subtitlePosition: Int = 100,
    val subtitleMarginY: Int = 30,
    val liftSubtitlesAboveControls: Boolean = true,
    val subtitleLiftMode: String = "auto",
    val subtitleManualLiftAmount: Int = 60,

    // Portrait & Panel Experience Settings
    val quickActionsStyle: String = "bubbles",
    val chaptersPanelLayout: String = "squeeze",
    val portraitSwipeDownAction: String = "collapse_state_1",
    val inPillActiveIndicatorMigrated: Boolean = false,

    // Legacy fields maintained for backward compatibility with existing saved JSON
    val topHeader: List<StudioToken> = emptyList(),
    val toolShelf: List<StudioToken> = emptyList(),
    val centerStage: List<StudioToken> = emptyList(),
    val aboveProgress: List<StudioToken> = emptyList(),
    val progressBar: List<StudioToken> = emptyList(),
    val bottomTransport: List<StudioToken> = emptyList(),
    val leftThumb: List<StudioToken> = emptyList(),
    val rightThumb: List<StudioToken> = emptyList()
) {
    fun resolveAmbientGlowHex(): String {
        return when (ambientGlowMode) {
            "cinema_warm" -> "#FFE0B2" // 2700K Warm Bias
            "cinema_daylight" -> "#E0F7FA" // 6500K Reference Neutral Bias
            "custom" -> if (ambientGlowColorHex.isNotBlank()) ambientGlowColorHex else "#4FC3F7"
            else -> "#4FC3F7" // "cool_cinema" (independent neutral Cool Cinema bias)
        }
    }

    /**
     * Ensures any legacy config is converted to the modular StudioSection schema.
     */
    fun withExperienceFrom(appSettings: AppSettings): StudioLayoutConfig {
        return copy(
            controlsTimeoutSeconds = appSettings.controlsTimeoutSeconds,
            controlsAnimation = this.controlsAnimation.takeIf { it.isNotBlank() } ?: appSettings.controlsAnimation,
            showStatusBarInPlayer = appSettings.showStatusBarInPlayer,
            showNavBarInPlayer = appSettings.showNavBarInPlayer,
            transparentStatusBarInLandscape = appSettings.transparentStatusBarInLandscape,
            transparentNavBarInLandscape = appSettings.transparentNavBarInLandscape,
            defaultAspectMode = appSettings.defaultAspectMode,
            progressBarStyle = this.progressBarStyle.takeIf { it.isNotBlank() } ?: appSettings.progressBarStyle,
            progressBarThickness = this.progressBarThickness.takeIf { it.isNotBlank() } ?: appSettings.progressBarThickness,
            progressBarColorHex = this.progressBarColorHex.takeIf { it.isNotBlank() } ?: appSettings.progressBarColor,
            progressBarPinStyle = this.progressBarPinStyle.takeIf { it.isNotBlank() } ?: appSettings.progressBarPinStyle,
            progressBarPinSize = this.progressBarPinSize.takeIf { it.isNotBlank() } ?: appSettings.progressBarPinSize,
            progressBarPinExcitedSize = this.progressBarPinExcitedSize.takeIf { it.isNotBlank() } ?: appSettings.progressBarPinExcitedSize,
            progressBarPinColorHex = this.progressBarPinColorHex.takeIf { it.isNotBlank() } ?: appSettings.progressBarPinColor,
            progressBarCapsuleHousing = this.progressBarCapsuleHousing.takeIf { it.isNotBlank() } ?: appSettings.progressBarCapsuleHousing,
            enableChaptersInSeekbar = appSettings.enableChaptersInSeekbar,
            enableSeekbarThumbnailPreview = appSettings.enableSeekbarThumbnailPreview,
            enableSeekbarFilmstripGallery = appSettings.enableSeekbarFilmstripGallery,
            filmstripStyle = appSettings.filmstripStyle,
            scrubbingEngine = appSettings.scrubbingEngine,
            mpvSeekPrecision = appSettings.mpvSeekPrecision,
            tapToSeek = appSettings.tapToSeek,
            enableFineScrubbing = appSettings.enableFineScrubbing,
            swipeOverlayStyle = appSettings.swipeOverlayStyle,
            swipeOverlayContainerMode = appSettings.swipeOverlayContainerMode,
            enableSeekSwipe = appSettings.enableSeekSwipe,
            enableVolumeSwipe = appSettings.enableVolumeSwipe,
            customVolumeColorHex = appSettings.customVolumeColorHex,
            enableBrightnessSwipe = appSettings.enableBrightnessSwipe,
            customBrightnessColorHex = appSettings.customBrightnessColorHex,
            enableSpeedSwipe = appSettings.enableSpeedSwipe,
            doubleTapSeekSeconds = appSettings.doubleTapSeekSeconds,
            doubleTapSeekAnimation = appSettings.doubleTapSeekAnimation,
            doubleTapCenterPlayPause = appSettings.doubleTapCenterPlayPause,
            pressHoldSpeed = appSettings.pressHoldSpeed,
            pressHold2x = appSettings.pressHold2x,
            hapticFeedback = appSettings.hapticFeedback,
            hapticSeek = appSettings.hapticSeek,
            hapticSeekbar = appSettings.hapticSeekbar,
            hapticVolumeBrightness = appSettings.hapticVolumeBrightness,
            hapticLock = appSettings.hapticLock,
            autoPlayNext = appSettings.autoPlayNext,
            subtitlesEnabledByDefault = appSettings.subtitlesEnabledByDefault,
            defaultSubtitleLanguage = appSettings.defaultSubtitleLanguage,
            subtitleFontSize = appSettings.subtitleFontSize,
            subtitleTextColor = appSettings.subtitleTextColor,
            subtitleBackgroundOpacity = appSettings.subtitleBackgroundOpacity,
            subtitleBoxStyle = appSettings.subtitleBoxStyle,
            subtitlePillRadiusPercent = appSettings.subtitlePillRadiusPercent,
            subtitleBold = appSettings.subtitleBold,
            subtitleBorderEnabled = appSettings.subtitleBorderEnabled,
            subtitleBorderSize = appSettings.subtitleBorderSize,
            subtitleShadowEnabled = appSettings.subtitleShadowEnabled,
            subtitleAlignment = appSettings.subtitleAlignment,
            subtitleScale = appSettings.subtitleScale,
            subtitleFitToVideo = appSettings.subtitleFitToVideo,
            subtitleAssOverride = appSettings.subtitleAssOverride,
            subtitleEncoding = appSettings.subtitleEncoding,
            subtitlePosition = appSettings.subtitlePosition,
            subtitleMarginY = appSettings.subtitleMarginY,
            liftSubtitlesAboveControls = appSettings.liftSubtitlesAboveControls,
            subtitleLiftMode = appSettings.subtitleLiftMode,
            subtitleManualLiftAmount = appSettings.subtitleManualLiftAmount,
            quickActionsStyle = appSettings.quickActionsStyle,
            chaptersPanelLayout = appSettings.chaptersPanelLayout,
            portraitSwipeDownAction = appSettings.portraitSwipeDownAction
        )
    }

    fun applyTo(appSettings: AppSettings): AppSettings {
        return appSettings.copy(
            controlsTimeoutSeconds = controlsTimeoutSeconds,
            controlsAnimation = controlsAnimation,
            showStatusBarInPlayer = showStatusBarInPlayer,
            showNavBarInPlayer = showNavBarInPlayer,
            transparentStatusBarInLandscape = transparentStatusBarInLandscape,
            transparentNavBarInLandscape = transparentNavBarInLandscape,
            defaultAspectMode = defaultAspectMode,
            progressBarStyle = progressBarStyle,
            progressBarThickness = progressBarThickness,
            progressBarColor = progressBarColorHex,
            progressBarPinStyle = progressBarPinStyle,
            progressBarPinSize = progressBarPinSize,
            progressBarPinExcitedSize = progressBarPinExcitedSize,
            progressBarPinColor = progressBarPinColorHex,
            progressBarCapsuleHousing = progressBarCapsuleHousing,
            enableChaptersInSeekbar = enableChaptersInSeekbar,
            enableSeekbarThumbnailPreview = enableSeekbarThumbnailPreview,
            enableSeekbarFilmstripGallery = enableSeekbarFilmstripGallery,
            filmstripStyle = filmstripStyle,
            scrubbingEngine = scrubbingEngine,
            mpvSeekPrecision = mpvSeekPrecision,
            tapToSeek = tapToSeek,
            enableFineScrubbing = enableFineScrubbing,
            swipeOverlayStyle = swipeOverlayStyle,
            swipeOverlayContainerMode = swipeOverlayContainerMode,
            enableSeekSwipe = enableSeekSwipe,
            enableVolumeSwipe = enableVolumeSwipe,
            customVolumeColorHex = customVolumeColorHex,
            enableBrightnessSwipe = enableBrightnessSwipe,
            customBrightnessColorHex = customBrightnessColorHex,
            enableSpeedSwipe = enableSpeedSwipe,
            doubleTapSeekSeconds = doubleTapSeekSeconds,
            doubleTapSeekAnimation = doubleTapSeekAnimation,
            doubleTapCenterPlayPause = doubleTapCenterPlayPause,
            pressHoldSpeed = pressHoldSpeed,
            pressHold2x = pressHold2x,
            hapticFeedback = hapticFeedback,
            hapticSeek = hapticSeek,
            hapticSeekbar = hapticSeekbar,
            hapticVolumeBrightness = hapticVolumeBrightness,
            hapticLock = hapticLock,
            autoPlayNext = autoPlayNext,
            subtitlesEnabledByDefault = subtitlesEnabledByDefault,
            defaultSubtitleLanguage = defaultSubtitleLanguage,
            subtitleFontSize = subtitleFontSize,
            subtitleTextColor = subtitleTextColor,
            subtitleBackgroundOpacity = subtitleBackgroundOpacity,
            subtitleBoxStyle = subtitleBoxStyle,
            subtitlePillRadiusPercent = subtitlePillRadiusPercent,
            subtitleBold = subtitleBold,
            subtitleBorderEnabled = subtitleBorderEnabled,
            subtitleBorderSize = subtitleBorderSize,
            subtitleShadowEnabled = subtitleShadowEnabled,
            subtitleAlignment = subtitleAlignment,
            subtitleScale = subtitleScale,
            subtitleFitToVideo = subtitleFitToVideo,
            subtitleAssOverride = subtitleAssOverride,
            subtitleEncoding = subtitleEncoding,
            subtitlePosition = subtitlePosition,
            subtitleMarginY = subtitleMarginY,
            liftSubtitlesAboveControls = liftSubtitlesAboveControls,
            subtitleLiftMode = subtitleLiftMode,
            subtitleManualLiftAmount = subtitleManualLiftAmount,
            quickActionsStyle = quickActionsStyle,
            chaptersPanelLayout = chaptersPanelLayout,
            portraitSwipeDownAction = portraitSwipeDownAction
        )
    }

    fun hasAnyCustomIconOverrides(): Boolean =
        sections.any { sec -> sec.tokens.any { it.hasCustomIconOverride() } }

    fun resetAllCustomIconsToMaster(): StudioLayoutConfig {
        return copy(
            sections = sections.map { sec ->
                sec.copy(tokens = sec.tokens.map { it.withoutCustomIconOverrides() })
            }
        )
    }

    fun ensureMigrated(): StudioLayoutConfig {
        val normalizedIconSet = StudioIconSet.normalize(iconSet)
        val isMasterGlass = headerButtonStyle == "glass"

        fun migrateInPillActiveIndicator(tok: StudioToken, parentGlass: Boolean): StudioToken {
            val effectivePill = when (tok.pillContainerMode) {
                StudioPillContainerMode.FRAMELESS -> false
                StudioPillContainerMode.CUSTOM -> true
                else -> if (tok.canonicalId == "seek_bar") false else (parentGlass && tok.hasPill)
            }
            val nestedParentGlass = when (tok.canonicalId) {
                "dropdown_chevron" -> when (tok.companionPillMode) {
                    StudioPillContainerMode.FRAMELESS -> false
                    StudioPillContainerMode.CUSTOM -> true
                    else -> effectivePill
                }
                else -> effectivePill
            }
            val updatedStyle = if (effectivePill && StudioActionRegistry.isStatefulAction(tok.canonicalId)) {
                StudioActiveIndicator.NONE
            } else {
                tok.activeIndicatorStyle
            }
            val updatedColor = if (effectivePill && StudioActionRegistry.isStatefulAction(tok.canonicalId) && tok.activeIndicatorColor == "accent") {
                StudioActiveColorMode.FOLLOW_PILL
            } else {
                tok.activeIndicatorColor
            }
            return tok.copy(
                activeIndicatorStyle = updatedStyle,
                activeIndicatorColor = updatedColor,
                nestedTokens = tok.nestedTokens.map { migrateInPillActiveIndicator(it, nestedParentGlass) },
                dropdownLeftTokens = tok.dropdownLeftTokens.map { migrateInPillActiveIndicator(it, nestedParentGlass) },
                dropdownCenterTokens = tok.dropdownCenterTokens.map { migrateInPillActiveIndicator(it, nestedParentGlass) },
                dropdownRightTokens = tok.dropdownRightTokens.map { migrateInPillActiveIndicator(it, nestedParentGlass) }
            )
        }

        val resolvedConfig = if (sections.isNotEmpty()) {
            val cleanedSections = sections.map { sec ->
                sec.copy(tokens = sec.tokens.filterNot { it.id.startsWith("scrim_") })
            }
            copy(iconSet = normalizedIconSet, sections = cleanedSections)
        } else {
            val migratedSections = mutableListOf<StudioSection>()
            if (topHeader.isNotEmpty()) {
                migratedSections.add(
                    StudioSection(
                        id = StudioZoneId.TOP_HEADER,
                        title = StudioZoneId.displayName(StudioZoneId.TOP_HEADER),
                        orientation = "horizontal",
                        yPercent = StudioZoneId.defaultYPercent(StudioZoneId.TOP_HEADER),
                        tokens = topHeader
                    )
                )
            }
            if (toolShelf.isNotEmpty()) {
                migratedSections.add(
                    StudioSection(
                        id = StudioZoneId.TOOL_SHELF,
                        title = StudioZoneId.displayName(StudioZoneId.TOOL_SHELF),
                        orientation = "horizontal",
                        yPercent = StudioZoneId.defaultYPercent(StudioZoneId.TOOL_SHELF),
                        tokens = toolShelf
                    )
                )
            }
            if (centerStage.isNotEmpty()) {
                migratedSections.add(
                    StudioSection(
                        id = StudioZoneId.CENTER_STAGE,
                        title = StudioZoneId.displayName(StudioZoneId.CENTER_STAGE),
                        orientation = "horizontal",
                        yPercent = StudioZoneId.defaultYPercent(StudioZoneId.CENTER_STAGE),
                        tokens = centerStage
                    )
                )
            }
            if (aboveProgress.isNotEmpty()) {
                migratedSections.add(
                    StudioSection(
                        id = StudioZoneId.ABOVE_PROGRESS,
                        title = StudioZoneId.displayName(StudioZoneId.ABOVE_PROGRESS),
                        orientation = "horizontal",
                        yPercent = StudioZoneId.defaultYPercent(StudioZoneId.ABOVE_PROGRESS),
                        tokens = aboveProgress
                    )
                )
            }
            if (progressBar.isNotEmpty()) {
                migratedSections.add(
                    StudioSection(
                        id = StudioZoneId.PROGRESS_BAR,
                        title = StudioZoneId.displayName(StudioZoneId.PROGRESS_BAR),
                        orientation = "horizontal",
                        yPercent = StudioZoneId.defaultYPercent(StudioZoneId.PROGRESS_BAR),
                        tokens = progressBar
                    )
                )
            }
            if (bottomTransport.isNotEmpty()) {
                migratedSections.add(
                    StudioSection(
                        id = StudioZoneId.BOTTOM_TRANSPORT,
                        title = StudioZoneId.displayName(StudioZoneId.BOTTOM_TRANSPORT),
                        orientation = "horizontal",
                        yPercent = StudioZoneId.defaultYPercent(StudioZoneId.BOTTOM_TRANSPORT),
                        tokens = bottomTransport
                    )
                )
            }
            if (leftThumb.isNotEmpty()) {
                migratedSections.add(
                    StudioSection(
                        id = StudioZoneId.LEFT_THUMB,
                        title = StudioZoneId.displayName(StudioZoneId.LEFT_THUMB),
                        orientation = "vertical",
                        yPercent = StudioZoneId.defaultYPercent(StudioZoneId.LEFT_THUMB),
                        xPercent = StudioZoneId.defaultXPercent(StudioZoneId.LEFT_THUMB),
                        tokens = leftThumb
                    )
                )
            }
            if (rightThumb.isNotEmpty()) {
                migratedSections.add(
                    StudioSection(
                        id = StudioZoneId.RIGHT_THUMB,
                        title = StudioZoneId.displayName(StudioZoneId.RIGHT_THUMB),
                        orientation = "vertical",
                        yPercent = StudioZoneId.defaultYPercent(StudioZoneId.RIGHT_THUMB),
                        xPercent = StudioZoneId.defaultXPercent(StudioZoneId.RIGHT_THUMB),
                        tokens = rightThumb
                    )
                )
            }

            val baseConfig = if (migratedSections.isEmpty()) this else copy(sections = migratedSections)
            baseConfig.copy(iconSet = normalizedIconSet)
        }

        if (resolvedConfig.inPillActiveIndicatorMigrated) return resolvedConfig
        return resolvedConfig.copy(
            inPillActiveIndicatorMigrated = true,
            sections = resolvedConfig.sections.map { sec ->
                sec.copy(tokens = sec.tokens.map { migrateInPillActiveIndicator(it, isMasterGlass) })
            }
        )
    }

    fun getTokensForZone(zoneId: String): List<StudioToken> {
        val found = sections.find { it.id == zoneId }
        if (found != null) return found.tokens
        return emptyList()
    }

    fun withTokensForZone(zoneId: String, tokens: List<StudioToken>): StudioLayoutConfig {
        val existingIdx = sections.indexOfFirst { it.id == zoneId }
        val updatedSections = if (existingIdx != -1) {
            sections.toMutableList().apply {
                this[existingIdx] = this[existingIdx].copy(tokens = tokens)
            }
        } else {
            sections + StudioSection(
                id = zoneId,
                title = StudioZoneId.displayName(zoneId),
                orientation = StudioZoneId.defaultOrientation(zoneId),
                yPercent = StudioZoneId.defaultYPercent(zoneId),
                xPercent = StudioZoneId.defaultXPercent(zoneId),
                tokens = tokens
            )
        }

        // Also update legacy field for safety
        val updatedLegacy = when (zoneId) {
            StudioZoneId.TOP_HEADER -> copy(topHeader = tokens)
            StudioZoneId.TOOL_SHELF -> copy(toolShelf = tokens)
            StudioZoneId.CENTER_STAGE -> copy(centerStage = tokens)
            StudioZoneId.ABOVE_PROGRESS -> copy(aboveProgress = tokens)
            StudioZoneId.PROGRESS_BAR -> copy(progressBar = tokens)
            StudioZoneId.BOTTOM_TRANSPORT -> copy(bottomTransport = tokens)
            StudioZoneId.LEFT_THUMB -> copy(leftThumb = tokens)
            StudioZoneId.RIGHT_THUMB -> copy(rightThumb = tokens)
            else -> this
        }
        return updatedLegacy.copy(sections = updatedSections)
    }

    fun withSectionPosition(zoneId: String, yPercent: Float, xPercent: Float = 0.5f): StudioLayoutConfig {
        val existingIdx = sections.indexOfFirst { it.id == zoneId }
        val updatedSections = if (existingIdx != -1) {
            sections.toMutableList().apply {
                this[existingIdx] = this[existingIdx].copy(
                    yPercent = yPercent.coerceIn(0f, 1f),
                    xPercent = xPercent.coerceIn(0f, 1f)
                )
            }
        } else {
            sections + StudioSection(
                id = zoneId,
                title = StudioZoneId.displayName(zoneId),
                orientation = StudioZoneId.defaultOrientation(zoneId),
                yPercent = yPercent.coerceIn(0f, 1f),
                xPercent = xPercent.coerceIn(0f, 1f),
                tokens = getTokensForZone(zoneId)
            )
        }
        return copy(sections = updatedSections)
    }

    /**
     * Nudges section vertically by proportional screen-height percentage (e.g. ±2% steps),
     * clearing fixed dp offset so exported presets align identically across all screen sizes.
     */
    fun withSectionNudgePercent(zoneId: String, deltaPercent: Float): StudioLayoutConfig {
        val existingIdx = sections.indexOfFirst { it.id == zoneId }
        val updatedSections = if (existingIdx != -1) {
            sections.toMutableList().apply {
                val sec = this[existingIdx]
                this[existingIdx] = sec.copy(
                    yPercent = sec.yPercent + deltaPercent,
                    yOffsetDp = 0f
                )
            }
        } else {
            val baseY = StudioZoneId.defaultYPercent(zoneId)
            sections + StudioSection(
                id = zoneId,
                title = StudioZoneId.displayName(zoneId),
                orientation = StudioZoneId.defaultOrientation(zoneId),
                yPercent = baseY + deltaPercent,
                xPercent = StudioZoneId.defaultXPercent(zoneId),
                tokens = getTokensForZone(zoneId),
                yOffsetDp = 0f
            )
        }
        return copy(sections = updatedSections)
    }

    /**
     * Nudges section vertically by direct DP offset (Approach A: 2dp steps, unlimited travel).
     */
    fun withSectionNudge(zoneId: String, deltaDp: Float): StudioLayoutConfig {
        val existingIdx = sections.indexOfFirst { it.id == zoneId }
        val updatedSections = if (existingIdx != -1) {
            sections.toMutableList().apply {
                val sec = this[existingIdx]
                this[existingIdx] = sec.copy(yOffsetDp = sec.yOffsetDp + deltaDp)
            }
        } else {
            sections + StudioSection(
                id = zoneId,
                title = StudioZoneId.displayName(zoneId),
                orientation = StudioZoneId.defaultOrientation(zoneId),
                yPercent = StudioZoneId.defaultYPercent(zoneId),
                xPercent = StudioZoneId.defaultXPercent(zoneId),
                tokens = getTokensForZone(zoneId),
                yOffsetDp = deltaDp
            )
        }
        return copy(sections = updatedSections)
    }

    fun withSectionItemSpacing(zoneId: String, spacingDp: Float): StudioLayoutConfig {
        val existingIdx = sections.indexOfFirst { it.id == zoneId }
        val clampedSpacing = spacingDp.coerceIn(0f, 48f)
        val updatedSections = if (existingIdx != -1) {
            sections.toMutableList().apply {
                val sec = this[existingIdx]
                this[existingIdx] = sec.copy(itemSpacingDp = clampedSpacing)
            }
        } else {
            sections + StudioSection(
                id = zoneId,
                title = StudioZoneId.displayName(zoneId),
                orientation = StudioZoneId.defaultOrientation(zoneId),
                yPercent = StudioZoneId.defaultYPercent(zoneId),
                xPercent = StudioZoneId.defaultXPercent(zoneId),
                tokens = getTokensForZone(zoneId),
                itemSpacingDp = clampedSpacing
            )
        }
        return copy(sections = updatedSections)
    }

    fun withSectionBoundsMode(zoneId: String, boundsMode: String): StudioLayoutConfig {
        val existingIdx = sections.indexOfFirst { it.id == zoneId }
        val updatedSections = if (existingIdx != -1) {
            sections.toMutableList().apply {
                val sec = this[existingIdx]
                this[existingIdx] = sec.copy(boundsMode = boundsMode)
            }
        } else {
            sections + StudioSection(
                id = zoneId,
                title = StudioZoneId.displayName(zoneId),
                orientation = StudioZoneId.defaultOrientation(zoneId),
                yPercent = StudioZoneId.defaultYPercent(zoneId),
                xPercent = StudioZoneId.defaultXPercent(zoneId),
                tokens = getTokensForZone(zoneId),
                boundsMode = boundsMode
            )
        }
        return copy(sections = updatedSections)
    }

    fun withResetSectionPosition(zoneId: String): StudioLayoutConfig {
        val existingIdx = sections.indexOfFirst { it.id == zoneId }
        val updatedSections = if (existingIdx != -1) {
            sections.toMutableList().apply {
                val sec = this[existingIdx]
                this[existingIdx] = sec.copy(
                    yPercent = StudioZoneId.defaultYPercent(zoneId),
                    xPercent = StudioZoneId.defaultXPercent(zoneId),
                    yOffsetDp = 0.0f
                )
            }
        } else {
            sections
        }
        return copy(sections = updatedSections)
    }

    /**
     * Sanitizes section configurations by filtering out internal scrim tokens.
     */
    /**
     * Sanitizes section configurations by filtering out internal scrim tokens
     * and ensuring stoppers and spacers have normalized percentage coordinates
     * for seamless cross-device portability.
     */
    fun withEnforcedIndestructibles(
        canvasWidthDp: Float = 800f,
        canvasHeightDp: Float = 390f
    ): StudioLayoutConfig {
        val migrated = ensureMigrated()
        val safeCanvas = canvasWidthDp.coerceAtLeast(320f)
        val safeHeight = canvasHeightDp.coerceAtLeast(240f)
        val sanitizedSections = migrated.sections.map { sec ->
            sec.copy(
                tokens = sec.tokens
                    .filterNot { it.id.startsWith("scrim_") }
                    .map { it.withNormalizedProportions(safeCanvas, safeHeight) }
            )
        }
        val sanitizedScrims = migrated.scrims.map { scrim ->
            if (scrim.heightPercent == null) {
                val pct = (scrim.heightDp / safeHeight * 100f).coerceIn(5f, 75f)
                scrim.copy(heightPercent = pct)
            } else {
                scrim
            }
        }
        return migrated.copy(sections = sanitizedSections, scrims = sanitizedScrims)
    }

    /**
     * Resolves the Master Pill Spec governing all tokens set to INHERIT container mode.
     * Backwards-compatible: falls back seamlessly to legacy pillTheme choices if masterPillSpec is null.
     */
    fun resolveMasterPillSpec(): StudioPillSpec {
        if (masterPillSpec != null) return masterPillSpec
        return when (pillTheme) {
            StudioPillTheme.LEGIT_APPLE_DEFAULT, "legit_apple_default" -> StudioPillSpec(
                recipe = "legit_apple_default",
                shape = "stadium",
                heightDp = 36f,
                paddingHDp = 14f,
                paddingVDp = 6f,
                cornerRadiusDp = 18f,
                shadowElevationDp = 4f,
                shadowBlurDp = 18f,
                shadowAlpha = 0.18f,
                shadowOffsetYDp = 2f,
                isFrostedGlass = true,
                blurRadiusDp = 24f,
                saturationBoost = 1.8f,
                fillColorHex = "#787880",
                bgTopAlpha = 0.28f,
                bgBottomAlpha = 0.28f,
                borderColorHex = "#FFFFFF",
                borderWidthDp = 0.5f,
                borderTopAlpha = 0.28f,
                borderBottomAlpha = 0.28f,
                pressScale = 0.94f,
                hapticFeedbackType = "tick"
            )
            StudioPillTheme.LEGIT_APPLE_DARK, "legit_apple_dark" -> StudioPillSpec(
                recipe = "legit_apple_dark",
                shape = "stadium",
                heightDp = 36f,
                paddingHDp = 14f,
                paddingVDp = 6f,
                cornerRadiusDp = 18f,
                shadowElevationDp = 4f,
                shadowBlurDp = 18f,
                shadowAlpha = 0.25f,
                shadowOffsetYDp = 2f,
                isFrostedGlass = true,
                blurRadiusDp = 24f,
                saturationBoost = 1.8f,
                fillColorHex = "#1E1E22",
                bgTopAlpha = 0.45f,
                bgBottomAlpha = 0.45f,
                borderColorHex = "#FFFFFF",
                borderWidthDp = 0.5f,
                borderTopAlpha = 0.14f,
                borderBottomAlpha = 0.14f,
                pressScale = 0.94f,
                hapticFeedbackType = "tick"
            )
            StudioPillTheme.LEGIT_APPLE_LIGHT, "legit_apple_light" -> StudioPillSpec(
                recipe = "legit_apple_light",
                shape = "stadium",
                heightDp = 36f,
                paddingHDp = 14f,
                paddingVDp = 6f,
                cornerRadiusDp = 18f,
                shadowElevationDp = 3f,
                shadowBlurDp = 18f,
                shadowAlpha = 0.10f,
                shadowOffsetYDp = 1.5f,
                isFrostedGlass = true,
                blurRadiusDp = 24f,
                saturationBoost = 1.8f,
                fillColorHex = "#FFFFFF",
                bgTopAlpha = 0.55f,
                bgBottomAlpha = 0.55f,
                borderColorHex = "#FFFFFF",
                borderWidthDp = 0.5f,
                borderTopAlpha = 0.70f,
                borderBottomAlpha = 0.70f,
                pressScale = 0.94f,
                hapticFeedbackType = "tick"
            )
            StudioPillTheme.LEGIT_APPLE_THICK, "legit_apple_thick" -> StudioPillSpec(
                recipe = "legit_apple_thick",
                shape = "stadium",
                heightDp = 38f,
                paddingHDp = 14f,
                paddingVDp = 6f,
                cornerRadiusDp = 19f,
                shadowElevationDp = 5f,
                shadowBlurDp = 24f,
                shadowAlpha = 0.30f,
                shadowOffsetYDp = 3f,
                isFrostedGlass = true,
                blurRadiusDp = 40f,
                saturationBoost = 1.8f,
                fillColorHex = "#3C3C43",
                bgTopAlpha = 0.60f,
                bgBottomAlpha = 0.60f,
                borderColorHex = "#FFFFFF",
                borderWidthDp = 0.5f,
                borderTopAlpha = 0.20f,
                borderBottomAlpha = 0.15f,
                pressScale = 0.94f,
                hapticFeedbackType = "tick"
            )
            StudioPillTheme.LEGIT_APPLE_THIN, "legit_apple_thin" -> StudioPillSpec(
                recipe = "legit_apple_thin",
                shape = "stadium",
                heightDp = 34f,
                paddingHDp = 12f,
                paddingVDp = 5f,
                cornerRadiusDp = 17f,
                shadowElevationDp = 2f,
                shadowBlurDp = 10f,
                shadowAlpha = 0.12f,
                shadowOffsetYDp = 1f,
                isFrostedGlass = true,
                blurRadiusDp = 14f,
                saturationBoost = 1.4f,
                fillColorHex = "#787880",
                bgTopAlpha = 0.14f,
                bgBottomAlpha = 0.14f,
                borderColorHex = "#FFFFFF",
                borderWidthDp = 0.5f,
                borderTopAlpha = 0.20f,
                borderBottomAlpha = 0.15f,
                pressScale = 0.95f,
                hapticFeedbackType = "tick"
            )
            StudioPillTheme.LEGIT_APPLE_LIQUID, "legit_apple_liquid" -> StudioPillSpec(
                recipe = "legit_apple_liquid",
                shape = "stadium",
                heightDp = 36f,
                paddingHDp = 14f,
                paddingVDp = 6f,
                cornerRadiusDp = 18f,
                shadowElevationDp = 6f,
                shadowBlurDp = 24f,
                shadowAlpha = 0.22f,
                shadowOffsetYDp = 4f,
                isFrostedGlass = true,
                blurRadiusDp = 10f,
                saturationBoost = 1.6f,
                fillColorHex = "#FFFFFF",
                bgTopAlpha = 0.10f,
                bgBottomAlpha = 0.10f,
                borderColorHex = "#FFFFFF",
                borderWidthDp = 0.5f,
                borderTopAlpha = 0.60f,
                borderBottomAlpha = 0.15f,
                pressScale = 0.94f,
                hapticFeedbackType = "tick"
            )
            StudioPillTheme.LEGIT_ANDROID_SCRIM, "legit_android_scrim" -> StudioPillSpec(
                recipe = "legit_android_scrim",
                shape = "stadium",
                heightDp = 36f,
                paddingHDp = 14f,
                paddingVDp = 6f,
                cornerRadiusDp = 18f,
                shadowElevationDp = 0f,
                shadowBlurDp = 0f,
                shadowAlpha = 0f,
                shadowOffsetYDp = 0f,
                isFrostedGlass = false,
                blurRadiusDp = 0f,
                saturationBoost = 1.0f,
                fillColorHex = "#000000",
                bgTopAlpha = 0.60f,
                bgBottomAlpha = 0.60f,
                borderColorHex = "#000000",
                borderWidthDp = 0f,
                borderTopAlpha = 0f,
                borderBottomAlpha = 0f,
                pressScale = 0.96f,
                hapticFeedbackType = "click"
            )
            StudioPillTheme.LEGIT_ANDROID_OUTLINE, "legit_android_outline" -> StudioPillSpec(
                recipe = "legit_android_outline",
                shape = "stadium",
                heightDp = 36f,
                paddingHDp = 14f,
                paddingVDp = 6f,
                cornerRadiusDp = 18f,
                shadowElevationDp = 0f,
                shadowBlurDp = 0f,
                shadowAlpha = 0f,
                shadowOffsetYDp = 0f,
                isFrostedGlass = false,
                blurRadiusDp = 0f,
                saturationBoost = 1.0f,
                fillColorHex = "#000000",
                bgTopAlpha = 0.55f,
                bgBottomAlpha = 0.55f,
                borderColorHex = "#FFFFFF",
                borderWidthDp = 1.0f,
                borderTopAlpha = 0.70f,
                borderBottomAlpha = 0.70f,
                pressScale = 0.96f,
                hapticFeedbackType = "tick"
            )
            StudioPillTheme.LEGIT_ANDROID_SOFT_SCRIM, "legit_android_soft_scrim" -> StudioPillSpec(
                recipe = "legit_android_soft_scrim",
                shape = "stadium",
                heightDp = 32f,
                paddingHDp = 16f,
                paddingVDp = 8f,
                cornerRadiusDp = 16f,
                shadowElevationDp = 0f,
                shadowBlurDp = 0f,
                shadowAlpha = 0f,
                shadowOffsetYDp = 0f,
                isFrostedGlass = false,
                blurRadiusDp = 0f,
                saturationBoost = 1.0f,
                fillColorHex = "#000000",
                bgTopAlpha = 0.40f,
                bgBottomAlpha = 0.40f,
                borderColorHex = "#000000",
                borderWidthDp = 0f,
                borderTopAlpha = 0f,
                borderBottomAlpha = 0f,
                pressScale = 0.96f,
                hapticFeedbackType = "tick"
            )
            StudioPillTheme.LEGIT_ANDROID_FROST_DARK, "legit_android_frost_dark" -> StudioPillSpec(
                recipe = "legit_android_frost_dark",
                shape = "stadium",
                heightDp = 36f,
                paddingHDp = 14f,
                paddingVDp = 6f,
                cornerRadiusDp = 18f,
                shadowElevationDp = 4f,
                shadowBlurDp = 16f,
                shadowAlpha = 0.25f,
                shadowOffsetYDp = 2f,
                isFrostedGlass = true,
                blurRadiusDp = 20f,
                saturationBoost = 1.0f,
                fillColorHex = "#141418",
                bgTopAlpha = 0.35f,
                bgBottomAlpha = 0.35f,
                borderColorHex = "#000000",
                borderWidthDp = 0f,
                borderTopAlpha = 0f,
                borderBottomAlpha = 0f,
                pressScale = 0.95f,
                hapticFeedbackType = "tick"
            )
            StudioPillTheme.LEGIT_ANDROID_FROST_LIGHT, "legit_android_frost_light" -> StudioPillSpec(
                recipe = "legit_android_frost_light",
                shape = "stadium",
                heightDp = 36f,
                paddingHDp = 14f,
                paddingVDp = 6f,
                cornerRadiusDp = 18f,
                shadowElevationDp = 2f,
                shadowBlurDp = 10f,
                shadowAlpha = 0.10f,
                shadowOffsetYDp = 1f,
                isFrostedGlass = true,
                blurRadiusDp = 18f,
                saturationBoost = 1.0f,
                fillColorHex = "#FFFFFF",
                bgTopAlpha = 0.40f,
                bgBottomAlpha = 0.40f,
                borderColorHex = "#FFFFFF",
                borderWidthDp = 1.0f,
                borderTopAlpha = 0.50f,
                borderBottomAlpha = 0.50f,
                pressScale = 0.95f,
                hapticFeedbackType = "tick"
            )
            StudioPillTheme.LEGIT_ANDROID_ONEUI, "legit_android_oneui" -> StudioPillSpec(
                recipe = "legit_android_oneui",
                shape = "stadium",
                heightDp = 36f,
                paddingHDp = 14f,
                paddingVDp = 6f,
                cornerRadiusDp = 18f,
                shadowElevationDp = 4f,
                shadowBlurDp = 20f,
                shadowAlpha = 0.20f,
                shadowOffsetYDp = 2f,
                isFrostedGlass = true,
                blurRadiusDp = 28f,
                saturationBoost = 1.05f,
                fillColorHex = "#FFFFFF",
                bgTopAlpha = 0.18f,
                bgBottomAlpha = 0.18f,
                borderColorHex = "#FFFFFF",
                borderWidthDp = 1.0f,
                borderTopAlpha = 0.25f,
                borderBottomAlpha = 0.25f,
                pressScale = 0.95f,
                hapticFeedbackType = "tick"
            )
            StudioPillTheme.LEGIT_ANDROID_M3_TONAL, "legit_android_m3_tonal" -> StudioPillSpec(
                recipe = "legit_android_m3_tonal",
                shape = "stadium",
                heightDp = 38f,
                paddingHDp = 16f,
                paddingVDp = 7f,
                cornerRadiusDp = 19f,
                shadowElevationDp = 2f,
                shadowBlurDp = 6f,
                shadowAlpha = 0.25f,
                shadowOffsetYDp = 1f,
                isFrostedGlass = false,
                blurRadiusDp = 0f,
                saturationBoost = 1.0f,
                fillColorHex = "#4A4458",
                bgTopAlpha = 1.0f,
                bgBottomAlpha = 1.0f,
                borderColorHex = "#000000",
                borderWidthDp = 0f,
                borderTopAlpha = 0f,
                borderBottomAlpha = 0f,
                pressScale = 0.95f,
                hapticFeedbackType = "tick"
            )
            StudioPillTheme.LEGIT_ANDROID_M3_EFAB, "legit_android_m3_efab" -> StudioPillSpec(
                recipe = "legit_android_m3_efab",
                shape = "stadium",
                heightDp = 42f,
                paddingHDp = 18f,
                paddingVDp = 9f,
                cornerRadiusDp = 21f,
                shadowElevationDp = 4f,
                shadowBlurDp = 10f,
                shadowAlpha = 0.30f,
                shadowOffsetYDp = 3f,
                isFrostedGlass = false,
                blurRadiusDp = 0f,
                saturationBoost = 1.0f,
                fillColorHex = "#D0BCFF",
                bgTopAlpha = 1.0f,
                bgBottomAlpha = 1.0f,
                borderColorHex = "#000000",
                borderWidthDp = 0f,
                borderTopAlpha = 0f,
                borderBottomAlpha = 0f,
                pressScale = 0.94f,
                hapticFeedbackType = "tick"
            )
            StudioPillTheme.LEGIT_ANDROID_M3_TOOLBAR, "legit_android_m3_toolbar" -> StudioPillSpec(
                recipe = "legit_android_m3_toolbar",
                shape = "stadium",
                heightDp = 40f,
                paddingHDp = 14f,
                paddingVDp = 6f,
                cornerRadiusDp = 20f,
                shadowElevationDp = 4f,
                shadowBlurDp = 12f,
                shadowAlpha = 0.35f,
                shadowOffsetYDp = 2f,
                isFrostedGlass = false,
                blurRadiusDp = 0f,
                saturationBoost = 1.0f,
                fillColorHex = "#2B2930",
                bgTopAlpha = 1.0f,
                bgBottomAlpha = 1.0f,
                borderColorHex = "#000000",
                borderWidthDp = 0f,
                borderTopAlpha = 0f,
                borderBottomAlpha = 0f,
                pressScale = 0.95f,
                hapticFeedbackType = "tick"
            )
            "ios_avplayer" -> StudioPillSpec(
                recipe = "ios_avplayer",
                shape = "stadium",
                heightDp = 36f,
                paddingHDp = 14f,
                paddingVDp = 6f,
                cornerRadiusDp = 18f,
                shadowElevationDp = 4f,
                shadowBlurDp = 10f,
                shadowAlpha = 0.35f,
                shadowOffsetYDp = 2f,
                isFrostedGlass = true,
                blurRadiusDp = 16f,
                saturationBoost = 1.35f,
                fillColorHex = "#1C1C1E",
                bgTopAlpha = 0.50f,
                bgBottomAlpha = 0.40f,
                borderColorHex = "#FFFFFF",
                borderWidthDp = 0.75f,
                borderTopAlpha = 0.28f,
                borderBottomAlpha = 0.10f,
                pressScale = 0.94f,
                hapticFeedbackType = "tick"
            )
            "infuse_cinema" -> StudioPillSpec(
                recipe = "infuse_cinema",
                shape = "stadium",
                heightDp = 34f,
                paddingHDp = 12f,
                paddingVDp = 5f,
                cornerRadiusDp = 17f,
                shadowElevationDp = 5f,
                shadowBlurDp = 12f,
                shadowAlpha = 0.45f,
                shadowOffsetYDp = 2.5f,
                isFrostedGlass = true,
                blurRadiusDp = 12f,
                saturationBoost = 1.20f,
                fillColorHex = "#0F0F12",
                bgTopAlpha = 0.72f,
                bgBottomAlpha = 0.65f,
                borderColorHex = "#FFFFFF",
                borderWidthDp = 1.0f,
                borderTopAlpha = 0.32f,
                borderBottomAlpha = 0.14f,
                pressScale = 0.94f,
                hapticFeedbackType = "tick"
            )
            "youtube_hud" -> StudioPillSpec(
                recipe = "youtube_hud",
                shape = "stadium",
                heightDp = 32f,
                paddingHDp = 12f,
                paddingVDp = 4f,
                cornerRadiusDp = 16f,
                shadowElevationDp = 3f,
                shadowBlurDp = 8f,
                shadowAlpha = 0.40f,
                shadowOffsetYDp = 2f,
                isFrostedGlass = false,
                blurRadiusDp = 0f,
                saturationBoost = 1.0f,
                fillColorHex = "#0F0F0F",
                bgTopAlpha = 0.85f,
                bgBottomAlpha = 0.80f,
                borderWidthDp = 0f,
                borderTopAlpha = 0f,
                borderBottomAlpha = 0f
            )
            "mx_compact_badge" -> StudioPillSpec(
                recipe = "mx_compact_badge",
                shape = "stadium",
                heightDp = 22f,
                paddingHDp = 7f,
                paddingVDp = 2f,
                cornerRadiusDp = 11f,
                shadowElevationDp = 2f,
                shadowBlurDp = 6f,
                shadowAlpha = 0.30f,
                shadowOffsetYDp = 1f,
                isFrostedGlass = false,
                blurRadiusDp = 0f,
                saturationBoost = 1.0f,
                fillColorHex = "#141419",
                bgTopAlpha = 0.70f,
                bgBottomAlpha = 0.60f,
                borderColorHex = "#94A3B8",
                borderWidthDp = 0.75f,
                borderTopAlpha = 0.35f,
                borderBottomAlpha = 0.18f
            )
            "samsung_one_ui" -> StudioPillSpec(
                recipe = "samsung_one_ui",
                shape = "squircle",
                heightDp = 38f,
                paddingHDp = 14f,
                paddingVDp = 6f,
                cornerRadiusDp = 13f,
                shadowElevationDp = 3f,
                shadowBlurDp = 8f,
                shadowAlpha = 0.25f,
                shadowOffsetYDp = 1.5f,
                isFrostedGlass = true,
                blurRadiusDp = 16f,
                saturationBoost = 1.25f,
                fillColorHex = "#1E1E28",
                bgTopAlpha = 0.60f,
                bgBottomAlpha = 0.50f,
                borderColorHex = "#FFFFFF",
                borderWidthDp = 0.75f,
                borderTopAlpha = 0.22f,
                borderBottomAlpha = 0.10f,
                pressScale = 0.95f,
                hapticFeedbackType = "tick"
            )
            "pitch_black_oled" -> StudioPillSpec(
                recipe = "pitch_black_oled",
                shape = "stadium",
                heightDp = 36f,
                paddingHDp = 14f,
                paddingVDp = 6f,
                cornerRadiusDp = 18f,
                shadowElevationDp = 1f,
                shadowBlurDp = 3f,
                shadowAlpha = 0.15f,
                shadowOffsetYDp = 1f,
                isFrostedGlass = false,
                blurRadiusDp = 0f,
                saturationBoost = 1.0f,
                fillColorHex = "#000000",
                bgTopAlpha = 0.98f,
                bgBottomAlpha = 0.95f,
                borderColorHex = "#FFFFFF",
                borderWidthDp = 0.5f,
                borderTopAlpha = 0.18f,
                borderBottomAlpha = 0.08f,
                contentSpacingDp = 6f,
                pressScale = 0.96f,
                hapticFeedbackType = "tick"
            )
            "midnight_slate" -> StudioPillSpec(
                recipe = "midnight_slate",
                shape = "stadium",
                heightDp = 36f,
                paddingHDp = 14f,
                paddingVDp = 6f,
                cornerRadiusDp = 18f,
                shadowElevationDp = 4f,
                shadowBlurDp = 10f,
                shadowAlpha = 0.35f,
                shadowOffsetYDp = 2f,
                isFrostedGlass = true,
                blurRadiusDp = 14f,
                saturationBoost = 1.30f,
                fillColorHex = "#0F172A",
                bgTopAlpha = 0.65f,
                bgBottomAlpha = 0.55f,
                borderColorHex = "#38BDF8",
                borderWidthDp = 0.75f,
                borderTopAlpha = 0.35f,
                borderBottomAlpha = 0.15f,
                contentSpacingDp = 6f,
                pressScale = 0.95f,
                hapticFeedbackType = "tick"
            )
            "hairline_wireframe" -> StudioPillSpec(
                recipe = "hairline_wireframe",
                shape = "stadium",
                heightDp = 36f,
                paddingHDp = 14f,
                paddingVDp = 6f,
                cornerRadiusDp = 18f,
                shadowElevationDp = 0f,
                shadowBlurDp = 0f,
                shadowAlpha = 0.0f,
                shadowOffsetYDp = 0f,
                isFrostedGlass = false,
                blurRadiusDp = 0f,
                saturationBoost = 1.0f,
                fillColorHex = "#000000",
                bgTopAlpha = 0.0f,
                bgBottomAlpha = 0.0f,
                borderColorHex = "#E2E8F0",
                borderWidthDp = 1.0f,
                borderTopAlpha = 0.40f,
                borderBottomAlpha = 0.25f,
                contentSpacingDp = 6f,
                pressScale = 0.96f,
                hapticFeedbackType = "tick"
            )
            StudioPillTheme.FROSTED_WHITE -> StudioPillSpec(
                recipe = "frosted_white",
                shape = "stadium",
                heightDp = 36f,
                paddingHDp = 14f,
                paddingVDp = 6f,
                cornerRadiusDp = 18f,
                shadowElevationDp = 3f,
                shadowBlurDp = 8f,
                shadowAlpha = 0.20f,
                shadowOffsetYDp = 1.5f,
                isFrostedGlass = true,
                blurRadiusDp = 20f,
                saturationBoost = 1.25f,
                fillColorHex = "#FFFFFF",
                bgTopAlpha = 0.20f,
                bgBottomAlpha = 0.14f,
                borderColorHex = "#FFFFFF",
                borderWidthDp = 0.75f,
                borderTopAlpha = 0.35f,
                borderBottomAlpha = 0.18f,
                contentSpacingDp = 6f,
                pressScale = 0.94f,
                hapticFeedbackType = "tick"
            )
            StudioPillTheme.HIGH_CONTRAST -> StudioPillSpec(
                recipe = "high_contrast",
                bgTopAlpha = 0.80f,
                bgBottomAlpha = 0.75f,
                borderTopAlpha = 0.35f,
                borderBottomAlpha = 0.20f,
                fillColorHex = "#000000",
                borderColorHex = "#FFFFFF"
            )
            StudioPillTheme.CUSTOM -> StudioPillSpec(
                recipe = "custom",
                bgTopAlpha = customPillOpacity,
                bgBottomAlpha = (customPillOpacity * 0.85f).coerceIn(0f, 1f),
                fillColorHex = customPillColorHex
            )
            else -> StudioPillSpec(
                recipe = "smoked_obsidian",
                bgTopAlpha = 0.50f,
                bgBottomAlpha = 0.45f,
                borderTopAlpha = 0.25f,
                borderBottomAlpha = 0.12f,
                fillColorHex = "#000000",
                borderColorHex = "#323545"
            )
        }
    }

    companion object {
        fun createYouTubeScrim(): StudioScrim = StudioScrim(
            id = "scrim_youtube",
            name = "YouTube 1:1 Scrim",
            yPercent = 0.5f,
            xPercent = 0.5f,
            widthPercent = 100f,
            heightDp = 180f,
            heightPercent = 46f,
            colorHex = "#000000",
            opacity = 1.0f,
            diffusion = "feathered"
        )

        fun defaultScrims(): List<StudioScrim> = listOf(
            StudioScrim(
                id = "scrim_top",
                name = "Top Scrim",
                yPercent = 0.0f,
                xPercent = 0.5f,
                widthPercent = 100f,
                heightDp = 88f,
                heightPercent = 22.5f,
                colorHex = "#000000",
                opacity = 0.75f,
                diffusion = "uniform"
            ),
            StudioScrim(
                id = "scrim_bottom",
                name = "Bottom Scrim",
                yPercent = 1.0f,
                xPercent = 0.5f,
                widthPercent = 100f,
                heightDp = 88f,
                heightPercent = 22.5f,
                colorHex = "#000000",
                opacity = 0.75f,
                diffusion = "uniform"
            )
        )
    }
}

/**
 * Resolves the physical vertical drop offset in dp for dropdown_chevron / quick_actions.
 * Prioritizes percentage-based offset (dropdownYOffsetPercent) for seamless cross-device portability.
 */
fun StudioToken.resolveDropdownYOffsetDp(screenHeightDp: Float = 390f): Float {
    val safeHeight = screenHeightDp.coerceAtLeast(240f)
    return if (dropdownYOffsetPercent != null) {
        safeHeight * (dropdownYOffsetPercent / 100f)
    } else {
        dropdownYOffsetDp
    }
}

/**
 * Resolves the maximum text width in dp for video titles, chapter pills, or dynamic text tokens.
 * Prioritizes percentage-based width (maxTextWidthPercent) for seamless cross-device portability.
 */
fun StudioToken.resolveMaxTextWidthDp(canvasWidthDp: Float = 800f): Float? {
    val safeCanvas = canvasWidthDp.coerceAtLeast(320f)
    return if (maxTextWidthPercent != null) {
        (safeCanvas * (maxTextWidthPercent / 100f)).coerceIn(40f, safeCanvas * 0.85f)
    } else {
        maxTextWidthDp
    }
}

/**
 * Ensures Stopper, Spacer, Dropdown Offset, and Max Text Width tokens have normalized percentage coordinates
 * so that exported layout configurations and settings backups adapt smoothly across all screen shapes and sizes.
 */
fun StudioToken.withNormalizedProportions(
    canvasWidthDp: Float = 800f,
    canvasHeightDp: Float = 390f
): StudioToken {
    val safeCanvas = canvasWidthDp.coerceAtLeast(320f)
    val safeHeight = canvasHeightDp.coerceAtLeast(240f)
    var tok = this
    if (tok.type == StudioTokenType.STOPPER || tok.type == StudioTokenType.RIGID_STOPPER) {
        if (tok.barrierPercent == null) {
            val offset = resolveStopperOffsetDp(tok, safeCanvas)
            val pct = (offset / safeCanvas * 100f).coerceIn(0f, 100f)
            tok = tok.copy(barrierPercent = pct)
        }
    } else if (tok.type == StudioTokenType.SPACER) {
        if (tok.barrierPercent == null) {
            val offset = resolveStopperOffsetDp(tok, safeCanvas)
            val pct = (offset / safeCanvas * 100f).coerceIn(0f, 100f)
            tok = tok.copy(barrierPercent = pct)
        }
        if (tok.spacerPercent == null) {
            val w = resolveSpacerWidthDp(tok, safeCanvas)
            val wPct = (w / safeCanvas * 100f).coerceIn(0f, 100f)
            tok = tok.copy(spacerPercent = wPct)
        }
    }
    if (tok.dropdownYOffsetPercent == null && tok.dropdownYOffsetDp != 0f) {
        val yPct = (tok.dropdownYOffsetDp / safeHeight * 100f).coerceIn(-40f, 80f)
        tok = tok.copy(dropdownYOffsetPercent = yPct)
    }
    if (tok.maxTextWidthPercent == null && tok.maxTextWidthDp != null) {
        val wPct = (tok.maxTextWidthDp!! / safeCanvas * 100f).coerceIn(10f, 85f)
        tok = tok.copy(maxTextWidthPercent = wPct)
    }
    return tok
}

/**
 * Complete catalog of all available actions, furniture, and structure tokens.
 */
object StudioCatalog {

    object Structure {
        val SEPARATOR = StudioToken(
            id = "separator",
            type = StudioTokenType.SEPARATOR,
            label = "Separator |"
        )
        val FIXED_SPACER_16 = StudioToken(
            id = "fixed_spacer",
            type = StudioTokenType.SPACER,
            label = "Fixed Spacer",
            spacerMode = StudioSpacerMode.FIXED,
            spacerDp = 16f
        )
        val ELASTIC_SPACER = StudioToken(
            id = "elastic_spacer",
            type = StudioTokenType.SPACER,
            label = "Elastic Expander",
            spacerMode = StudioSpacerMode.ELASTIC
        )
        val STOPPER = StudioToken(
            id = "stopper",
            type = StudioTokenType.STOPPER,
            label = "Stopper (Wall)"
        )

        val ALL = listOf(SEPARATOR, FIXED_SPACER_16, ELASTIC_SPACER, STOPPER)
    }

    object Transport {
        val PLAY_PAUSE = StudioToken(id = "play_pause", label = "Play / Pause", size = StudioTokenSize.XL)
        val PREV = StudioToken(id = "prev", label = "Previous", size = StudioTokenSize.M)
        val NEXT = StudioToken(id = "next", label = "Next", size = StudioTokenSize.M)
        val SEEK_BACK_10 = StudioToken(id = "seek_back_10", label = "-10s Seek", size = StudioTokenSize.M)
        val SEEK_FWD_10 = StudioToken(id = "seek_fwd_10", label = "+10s Seek", size = StudioTokenSize.M)
        val SHUFFLE = StudioToken(id = "shuffle", label = "Shuffle", size = StudioTokenSize.M)
        val LOOP = StudioToken(id = "loop", label = "Loop Mode", size = StudioTokenSize.M)
        val SPEED = StudioToken(id = "speed", label = "Speed Control", size = StudioTokenSize.M)
        val MUTE = StudioToken(id = "mute", label = "Mute / Unmute", size = StudioTokenSize.M)
        val SEEK_BAR = StudioToken(id = "seek_bar", type = StudioTokenType.FURNITURE, label = "Progress Bar", hasPill = false, pillContainerMode = StudioPillContainerMode.FRAMELESS)
        val TIME_ELAPSED = StudioToken(id = "time_elapsed", type = StudioTokenType.FURNITURE, label = "Elapsed Time")
        val TIME_DURATION = StudioToken(id = "time_duration", type = StudioTokenType.FURNITURE, label = "Total Time")
        val TIME_COMBINED = StudioToken(id = "time_combined", type = StudioTokenType.FURNITURE, label = "Timestamp (00:00 / 00:00)", size = StudioTokenSize.M, hasPill = true)

        val ALL = listOf(PLAY_PAUSE, PREV, NEXT, SEEK_BACK_10, SEEK_FWD_10, SHUFFLE, LOOP, SPEED, MUTE, SEEK_BAR, TIME_ELAPSED, TIME_DURATION, TIME_COMBINED)
    }

    object Action {
        val BACK = StudioToken(id = "back", label = "Back Arrow", size = StudioTokenSize.M)
        val VIDEO_TITLE = StudioToken(id = "video_title", type = StudioTokenType.FURNITURE, label = "Video Title")
        val OVERFLOW_MENU = StudioToken(id = "overflow_menu", label = "3-Dots Menu", size = StudioTokenSize.M)
        val LOCK = StudioToken(id = "lock", label = "Screen Lock", size = StudioTokenSize.M)
        val CAST = StudioToken(id = "cast", label = "Cast to TV", size = StudioTokenSize.M)
        val HW_DECODER = StudioToken(id = "hw_decoder", label = "HW Decoder", size = StudioTokenSize.M)
        val SUBTITLES = StudioToken(id = "subtitles", label = "Subtitles (CC)", size = StudioTokenSize.M)
        val QUALITY = StudioToken(id = "quality", label = "Quality", size = StudioTokenSize.M)
        val AUDIO_TRACK = StudioToken(id = "audio_track", label = "Audio Track", size = StudioTokenSize.M)
        val ASPECT_RATIO = StudioToken(id = "aspect_ratio", label = "Aspect Ratio", size = StudioTokenSize.M)
        val ROTATE = StudioToken(id = "rotate", label = "Rotate Screen", size = StudioTokenSize.M)
        val BOOKMARK = StudioToken(id = "bookmark", label = "Bookmark", size = StudioTokenSize.M)
        val CHAPTERS = StudioToken(id = "chapters", label = "Chapters Panel", size = StudioTokenSize.M)
        val PLAYLIST = StudioToken(id = "playlist", label = "Playlist & Folder", size = StudioTokenSize.M)
        val CHAPTER_PILL = StudioToken(id = "chapter_pill", type = StudioTokenType.FURNITURE, label = "Chapter Pill")
        val EQUALIZER = StudioToken(id = "equalizer", label = "Equalizer", size = StudioTokenSize.M)
        val PIP = StudioToken(id = "pip", label = "Picture-in-Picture", size = StudioTokenSize.M)
        val BACKGROUND_PLAY = StudioToken(id = "background_play", label = "Background Play", size = StudioTokenSize.M)
        val SCREENSHOT = StudioToken(id = "screenshot", label = "Screenshot", size = StudioTokenSize.M)
        val VIDEO_ROTATION_FLIP = StudioToken(id = "video_rotation_flip", label = "Video Rotation & Flip", size = StudioTokenSize.M)
        val INTERFACE_LAYOUT = StudioToken(id = "interface_layout", label = "Interface & Layout", size = StudioTokenSize.M)
        val MEDIA_INFO = StudioToken(id = "media_info", label = "Media Info", size = StudioTokenSize.M)
        val SHARE = StudioToken(id = "share", label = "Share Video", size = StudioTokenSize.M)
        val DROPDOWN_CHEVRON = StudioToken(id = "dropdown_chevron", label = "Dropdown Chevron", size = StudioTokenSize.M)
        val QUICK_ACTIONS = StudioToken(id = "quick_actions", label = "Quick Actions Bubble", size = StudioTokenSize.M)
        val FLOATING_PIN = StudioToken(id = "floating_pin", label = "Floating Pin", size = StudioTokenSize.M)
        val SUPER_BUTTON = StudioToken(id = "super_button", label = "Super Button (Aspect/Speed/Flip)", size = StudioTokenSize.M)
        val ISLAND_CONTAINER = StudioToken(
            id = "island_container",
            label = "Island Capsule",
            size = StudioTokenSize.M,
            hasPill = true,
            nestedTokenIds = listOf("subtitles", "audio_track", "aspect_ratio"),
            islandCornerRadiusDp = 20f,
            islandPaddingHDp = 8f,
            islandPaddingVDp = 4f,
            islandSpacingDp = 4f,
            islandBgAlpha = 0.40f,
            islandBorderAlpha = 0.50f,
            islandBorderWidthDp = 1.0f
        )

        val ALL = listOf(
            BACK, VIDEO_TITLE, OVERFLOW_MENU, LOCK, CAST, HW_DECODER,
            SUBTITLES, QUALITY, AUDIO_TRACK, ASPECT_RATIO, ROTATE, BOOKMARK,
            CHAPTERS, CHAPTER_PILL, EQUALIZER, PIP, BACKGROUND_PLAY, SCREENSHOT,
            VIDEO_ROTATION_FLIP, INTERFACE_LAYOUT, MEDIA_INFO, SHARE,
            DROPDOWN_CHEVRON, QUICK_ACTIONS, FLOATING_PIN, SUPER_BUTTON, ISLAND_CONTAINER
        )
    }
}

/**
 * Named layout profile for multi-slot persistence and sharing.
 */
@Serializable
data class NamedStudioPreset(
    val name: String,
    val config: StudioLayoutConfig,
    val createdAtMs: Long = System.currentTimeMillis()
)

/**
 * Serialization and cross-device transfer helper for custom studio layouts.
 */
object StudioPresetHelper {
    private val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true; prettyPrint = true; encodeDefaults = true }

    fun exportToJson(preset: NamedStudioPreset): String {
        val normalized = preset.copy(config = preset.config.withEnforcedIndestructibles())
        return json.encodeToString(NamedStudioPreset.serializer(), normalized)
    }

    fun importFromJson(jsonStr: String): NamedStudioPreset? {
        return runCatching {
            val preset = json.decodeFromString(NamedStudioPreset.serializer(), jsonStr.trim())
            preset.copy(config = preset.config.withEnforcedIndestructibles())
        }.getOrNull()
    }

    fun exportToString(preset: NamedStudioPreset): String {
        val normalized = preset.copy(config = preset.config.withEnforcedIndestructibles())
        val raw = json.encodeToString(NamedStudioPreset.serializer(), normalized)
        val base64 = android.util.Base64.encodeToString(raw.toByteArray(Charsets.UTF_8), android.util.Base64.NO_WRAP)
        return "FPLAYER-LAYOUT:v1:$base64"
    }

    fun importFromString(data: String): NamedStudioPreset? {
        return runCatching {
            val trimmed = data.trim()
            val preset = if (trimmed.startsWith("{")) {
                json.decodeFromString(NamedStudioPreset.serializer(), trimmed)
            } else {
                val base64 = when {
                    trimmed.startsWith("FPLAYER-LAYOUT:v1:") -> trimmed.removePrefix("FPLAYER-LAYOUT:v1:")
                    else -> trimmed
                }
                val jsonStr = String(android.util.Base64.decode(base64, android.util.Base64.DEFAULT), Charsets.UTF_8)
                json.decodeFromString(NamedStudioPreset.serializer(), jsonStr)
            }
            preset.copy(config = preset.config.withEnforcedIndestructibles())
        }.getOrNull()
    }
}

data class FactoryPresetMeta(
    val name: String,
    val shortLabel: String,
    val assetPath: String,
    val description: String,
    val badge: String = "",
    val isDefault: Boolean = false
)

data class SeedPresetMeta(
    val name: String,
    val assetPath: String
)

/**
 * Factory defaults to clone tested baselines.
 */
object StudioTemplates {

    const val PRESET_PILL_YOUTUBE = "Youtube PILL"
    const val PRESET_CLEAN_YOUTUBE = "Youtube Clean"
    const val PRESET_LEGACY_MX = "Legacy MX Player"
    const val PRESET_MODERN_MX = "Modern MX Player"
    const val PRESET_BLANK = "Blank Canvas"
    const val DEFAULT_PRESET_NAME = PRESET_PILL_YOUTUBE

    val FACTORY_PRESETS: List<FactoryPresetMeta> = listOf(
        FactoryPresetMeta(
            name = PRESET_PILL_YOUTUBE,
            shortLabel = "YT PILL",
            assetPath = "presets/youtube_pill.json",
            description = "Modern capsule pills, frameless swipe HUDs, and balanced YouTube-style controls.",
            badge = "DEFAULT",
            isDefault = true
        ),
        FactoryPresetMeta(
            name = PRESET_CLEAN_YOUTUBE,
            shortLabel = "YT Clean",
            assetPath = "presets/youtube_clean.json",
            description = "Sleek open YouTube layout with signature crimson seekbar and minimal clutter.",
            badge = "OPEN"
        ),
        FactoryPresetMeta(
            name = PRESET_LEGACY_MX,
            shortLabel = "Legacy MX",
            assetPath = "presets/legacy_mx_player.json",
            description = "Classic MX-inspired layout with thick blue seekbar, full system bars, and familiar tools.",
            badge = "CLASSIC"
        ),
        FactoryPresetMeta(
            name = PRESET_MODERN_MX,
            shortLabel = "Modern MX",
            assetPath = "presets/modern_mx_player.json",
            description = "Refreshed frameless MX layout with mpv-android seekbar, full system bars, and sleek controls.",
            badge = "MODERN"
        )
    )

    val EXTRA_SEED_PRESETS: List<SeedPresetMeta> = listOf(
        SeedPresetMeta(name = "Eno", assetPath = "presets/eno.json"),
        SeedPresetMeta(name = "Apple Pill", assetPath = "presets/apple_pill.json"),
        SeedPresetMeta(name = "Reputation", assetPath = "presets/reputation.json")
    )

    val FACTORY_PRESET_NAMES: List<String> = listOf(
        PRESET_PILL_YOUTUBE,
        PRESET_CLEAN_YOUTUBE,
        PRESET_LEGACY_MX,
        PRESET_MODERN_MX,
        PRESET_BLANK
    )

    fun isFactoryPreset(presetName: String?): Boolean {
        return presetName.isNullOrBlank() || presetName in FACTORY_PRESET_NAMES
    }

    @Volatile
    private var appContext: Context? = null
    private val presetCache = ConcurrentHashMap<String, StudioLayoutConfig>()
    private val presetJson = Json { ignoreUnknownKeys = true }

    fun init(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
        }
    }

    private fun resolveCanonicalFactoryName(name: String): String = when (name.lowercase()) {
        "pill youtube", "pill_youtube", PRESET_PILL_YOUTUBE.lowercase() -> PRESET_PILL_YOUTUBE
        "clean youtube", "clean_youtube", PRESET_CLEAN_YOUTUBE.lowercase() -> PRESET_CLEAN_YOUTUBE
        "legacy mx player", "legacy_mx_player", PRESET_LEGACY_MX.lowercase() -> PRESET_LEGACY_MX
        "modern mx player", "modern_mx_player", "modern_mx", PRESET_MODERN_MX.lowercase() -> PRESET_MODERN_MX
        else -> name
    }

    fun loadFactoryPreset(name: String, context: Context? = appContext): StudioLayoutConfig {
        val canonical = resolveCanonicalFactoryName(name)
        presetCache[canonical]?.let { return it }
        val meta = FACTORY_PRESETS.firstOrNull { it.name.equals(canonical, ignoreCase = true) }
        val ctx = context ?: appContext
        if (meta != null && ctx != null) {
            val loaded = runCatching {
                ctx.assets.open(meta.assetPath).bufferedReader().use { it.readText() }.let { raw ->
                    presetJson.decodeFromString(NamedStudioPreset.serializer(), raw)
                        .config
                        .ensureMigrated()
                        .withEnforcedIndestructibles()
                }
            }.getOrNull()
            if (loaded != null) {
                presetCache[meta.name] = loaded
                return loaded
            }
        }
        return when (canonical.lowercase()) {
            PRESET_CLEAN_YOUTUBE.lowercase(), "bottom" -> cloneClassicBottom()
            PRESET_LEGACY_MX.lowercase(), "minimalist" -> cloneClassicCenter()
            else -> cloneClassicCenter()
        }
    }

    fun loadExtraSeedPresets(context: Context? = appContext): List<NamedStudioPreset> {
        val ctx = context ?: appContext ?: return emptyList()
        return EXTRA_SEED_PRESETS.mapNotNull { meta ->
            runCatching {
                ctx.assets.open(meta.assetPath).bufferedReader().use { it.readText() }.let { raw ->
                    val parsed = presetJson.decodeFromString(NamedStudioPreset.serializer(), raw)
                    NamedStudioPreset(
                        name = meta.name,
                        createdAtMs = parsed.createdAtMs,
                        config = parsed.config.ensureMigrated().withEnforcedIndestructibles()
                    )
                }
            }.getOrNull()
        }
    }

    fun clonePillYouTube(context: Context? = appContext): StudioLayoutConfig =
        loadFactoryPreset(PRESET_PILL_YOUTUBE, context)

    fun cloneCleanYouTube(context: Context? = appContext): StudioLayoutConfig =
        loadFactoryPreset(PRESET_CLEAN_YOUTUBE, context)

    fun cloneLegacyMxPlayer(context: Context? = appContext): StudioLayoutConfig =
        loadFactoryPreset(PRESET_LEGACY_MX, context)

    fun cloneModernMxPlayer(context: Context? = appContext): StudioLayoutConfig =
        loadFactoryPreset(PRESET_MODERN_MX, context)

    fun cloneClassicCenter(): StudioLayoutConfig {
        val topSec = StudioSection(
            id = StudioZoneId.TOP_HEADER,
            title = "Top Header",
            orientation = "horizontal",
            yPercent = 0.05f,
            tokens = listOf(
                StudioCatalog.Action.BACK,
                StudioCatalog.Action.VIDEO_TITLE,
                StudioCatalog.Structure.ELASTIC_SPACER,
                StudioCatalog.Action.CAST,
                StudioCatalog.Action.HW_DECODER,
                StudioCatalog.Action.SUBTITLES,
                StudioCatalog.Action.BOOKMARK,
                StudioCatalog.Action.OVERFLOW_MENU
            )
        )
        val centerSec = StudioSection(
            id = StudioZoneId.CENTER_STAGE,
            title = "Center Stage",
            orientation = "horizontal",
            yPercent = 0.50f,
            tokens = listOf(
                StudioCatalog.Transport.PREV,
                StudioToken(id = "spacer_center_1", type = StudioTokenType.SPACER, spacerDp = 24f),
                StudioCatalog.Transport.PLAY_PAUSE,
                StudioToken(id = "spacer_center_2", type = StudioTokenType.SPACER, spacerDp = 24f),
                StudioCatalog.Transport.NEXT
            )
        )
        val progressSec = StudioSection(
            id = StudioZoneId.PROGRESS_BAR,
            title = "Progress Bar",
            orientation = "horizontal",
            yPercent = 0.88f,
            tokens = listOf(
                StudioCatalog.Transport.TIME_ELAPSED,
                StudioToken(id = "spacer_time_1", type = StudioTokenType.SPACER, spacerDp = 8f),
                StudioCatalog.Transport.SEEK_BAR,
                StudioToken(id = "spacer_time_2", type = StudioTokenType.SPACER, spacerDp = 8f),
                StudioCatalog.Transport.TIME_DURATION
            )
        )

        return StudioLayoutConfig(
            iconSet = StudioIconSet.MATERIAL_3,
            headerButtonStyle = "glass",
            pillTheme = StudioPillTheme.SMOKED_OBSIDIAN,
            sections = listOf(topSec, centerSec, progressSec),
            scrims = StudioLayoutConfig.defaultScrims(),
            topHeader = topSec.tokens,
            centerStage = centerSec.tokens,
            progressBar = progressSec.tokens
        )
    }

    fun cloneClassicBottom(): StudioLayoutConfig {
        val topSec = StudioSection(
            id = StudioZoneId.TOP_HEADER,
            title = "Top Header",
            orientation = "horizontal",
            yPercent = 0.05f,
            tokens = listOf(
                StudioCatalog.Action.BACK,
                StudioCatalog.Action.VIDEO_TITLE,
                StudioCatalog.Structure.ELASTIC_SPACER,
                StudioCatalog.Action.CAST,
                StudioCatalog.Action.HW_DECODER,
                StudioCatalog.Action.SUBTITLES,
                StudioCatalog.Action.BOOKMARK,
                StudioCatalog.Action.OVERFLOW_MENU
            )
        )
        val progressSec = StudioSection(
            id = StudioZoneId.PROGRESS_BAR,
            title = "Progress Bar",
            orientation = "horizontal",
            yPercent = 0.82f,
            tokens = listOf(
                StudioCatalog.Transport.TIME_ELAPSED,
                StudioToken(id = "spacer_time_1", type = StudioTokenType.SPACER, spacerDp = 8f),
                StudioCatalog.Transport.SEEK_BAR,
                StudioToken(id = "spacer_time_2", type = StudioTokenType.SPACER, spacerDp = 8f),
                StudioCatalog.Transport.TIME_DURATION
            )
        )
        val btmSec = StudioSection(
            id = StudioZoneId.BOTTOM_TRANSPORT,
            title = "Bottom Transport",
            orientation = "horizontal",
            yPercent = 0.94f,
            tokens = listOf(
                StudioCatalog.Transport.PREV,
                StudioToken(id = "spacer_btm_1", type = StudioTokenType.SPACER, spacerDp = 12f),
                StudioCatalog.Transport.PLAY_PAUSE,
                StudioToken(id = "spacer_btm_2", type = StudioTokenType.SPACER, spacerDp = 12f),
                StudioCatalog.Transport.NEXT
            )
        )

        return StudioLayoutConfig(
            iconSet = StudioIconSet.MATERIAL_3,
            headerButtonStyle = "glass",
            pillTheme = StudioPillTheme.SMOKED_OBSIDIAN,
            sections = listOf(topSec, progressSec, btmSec),
            scrims = StudioLayoutConfig.defaultScrims(),
            topHeader = topSec.tokens,
            progressBar = progressSec.tokens,
            bottomTransport = btmSec.tokens
        )
    }

    fun cloneMinimalist(): StudioLayoutConfig {
        val topSec = StudioSection(
            id = StudioZoneId.TOP_HEADER,
            title = "Top Header",
            orientation = "horizontal",
            yPercent = 0.05f,
            tokens = listOf(
                StudioCatalog.Action.BACK,
                StudioCatalog.Action.VIDEO_TITLE,
                StudioCatalog.Structure.ELASTIC_SPACER,
                StudioCatalog.Action.OVERFLOW_MENU
            )
        )
        val progressSec = StudioSection(
            id = StudioZoneId.PROGRESS_BAR,
            title = "Progress Bar",
            orientation = "horizontal",
            yPercent = 0.92f,
            tokens = listOf(
                StudioCatalog.Transport.SEEK_BAR
            )
        )

        return StudioLayoutConfig(
            iconSet = StudioIconSet.MATERIAL_3,
            headerButtonStyle = "glass",
            pillTheme = StudioPillTheme.SMOKED_OBSIDIAN,
            sections = listOf(topSec, progressSec),
            scrims = StudioLayoutConfig.defaultScrims(),
            topHeader = topSec.tokens,
            progressBar = progressSec.tokens
        )
    }

    fun cloneBlank(baseSettings: AppSettings? = null): StudioLayoutConfig {
        val base = StudioLayoutConfig(
            iconSet = StudioIconSet.MATERIAL_3,
            headerButtonStyle = "glass",
            pillTheme = StudioPillTheme.SMOKED_OBSIDIAN,
            sections = emptyList(),
            scrims = emptyList()
        )
        return if (baseSettings != null) base.withExperienceFrom(baseSettings) else base
    }

    fun starterForPreset(preset: String): StudioLayoutConfig = when (preset.lowercase()) {
        PRESET_CLEAN_YOUTUBE.lowercase(), "clean youtube", "clean_youtube", "bottom" -> cloneCleanYouTube()
        PRESET_LEGACY_MX.lowercase(), "legacy_mx_player", "minimalist" -> cloneLegacyMxPlayer()
        PRESET_MODERN_MX.lowercase(), "modern_mx_player", "modern_mx" -> cloneModernMxPlayer()
        "blank", "empty", PRESET_BLANK.lowercase() -> cloneBlank()
        else -> clonePillYouTube()
    }
}
