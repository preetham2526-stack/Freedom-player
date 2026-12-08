package com.freedom.player.core.data

import kotlinx.serialization.Serializable

/**
 * Token types supported by the Customizable Layout Engine.
 */
object LayoutTokenType {
    const val ACTION = "action"
    const val FURNITURE = "furniture"
    const val SPACER = "spacer"
    const val STOPPER = "stopper"
    const val DIVIDER = "divider"
    const val SEPARATOR = "separator"
    const val EXPANDER = "expander"
}

/**
 * Well-known action and furniture IDs within the player ecosystem.
 */
object LayoutTokenId {
    // Navigation & Global
    const val BACK = "back"
    const val VIDEO_TITLE = "video_title"
    const val OVERFLOW_MENU = "overflow_menu" // Indestructible token!

    // Header Actions
    const val ASPECT_RATIO = "aspect_ratio"
    const val CAST = "cast"
    const val HW_DECODER = "hw_decoder"
    const val SUBTITLES = "subtitles"
    const val BOOKMARK = "bookmark"
    const val PLAYLIST = "playlist"

    // Quick Tool Bubbles / Floating Actions
    const val ROTATE = "rotate"
    const val LOOP = "loop"
    const val SPEED = "speed"
    const val MUTE = "mute"
    const val EQUALIZER = "equalizer"
    const val PIP = "pip"
    const val BACKGROUND_PLAY = "background_play"
    const val LOCK = "lock"

    // Playback Transport
    const val PREV = "prev"
    const val PLAY_PAUSE = "play_pause"
    const val NEXT = "next"
    const val SEEK_BACKWARD_10 = "seek_backward_10"
    const val SEEK_FORWARD_10 = "seek_forward_10"
    const val AUDIO_TRACK = "audio_track"
    const val SCREENSHOT = "screenshot"

    // Timeline Furniture
    const val SEEK_BAR = "seek_bar"
    const val TIME_ELAPSED = "time_elapsed"
    const val TIME_DURATION = "time_duration"
    const val TIME_COMBINED = "time_combined"
    const val CHAPTER_PILLS = "chapter_pills"
}

/**
 * Spacer sizing and compression behavior modes.
 */
object SpacerMode {
    const val FIXED_DP = "fixed_dp"
    const val FLEX_WEIGHT = "flex_weight"
    const val ELASTIC_TITLE_COMPRESS = "elastic_title_compress"
    const val ELASTIC = "elastic"
}

/**
 * Standard token sizing tiers.
 */
object TokenSize {
    const val S = "S"   // 32.dp
    const val M = "M"   // 42.dp - standard touch boundary
    const val L = "L"   // 56.dp
    const val XL = "XL" // 72.dp - prominent center play disc
}

/**
 * A discrete layout item in a zone's token stream.
 */
@Serializable
data class CustomLayoutToken(
    val type: String, // action, furniture, spacer, stopper, divider, expander
    val id: String = "",
    val size: String = TokenSize.M,
    val spacerMode: String = SpacerMode.FIXED_DP,
    val value: Float = 0f, // width in dp (for fixed spacer) or flex weight
    val children: List<CustomLayoutToken> = emptyList() // child tokens for expander popover
)

/**
 * Grid layout specification representing the 8 zones for a player variant.
 */
@Serializable
data class CustomGridLayout(
    val headerZone: List<CustomLayoutToken> = emptyList(),
    val leftVerticalStrip: List<CustomLayoutToken> = emptyList(),
    val rightVerticalStrip: List<CustomLayoutToken> = emptyList(),
    val toolBubbleZone: List<CustomLayoutToken> = emptyList(),
    val belowToolZone: List<CustomLayoutToken> = emptyList(),
    val centerCanvasZone: List<CustomLayoutToken> = emptyList(),
    val aboveProgressZone: List<CustomLayoutToken> = emptyList(),
    val bottomTransportZone: List<CustomLayoutToken> = emptyList(),
    val headerButtonStyle: String = "glass" // "glass" | "frameless"
) {
    /**
     * Enforces the Indestructible Token Rule: Ensures the overflow_menu [⋮]
     * is ALWAYS present in the layout so the user cannot be locked out of edit mode.
     */
    fun withEnforcedIndestructibleTokens(): CustomGridLayout {
        val hasOverflow = headerZone.any { it.id == LayoutTokenId.OVERFLOW_MENU } ||
                toolBubbleZone.any { it.id == LayoutTokenId.OVERFLOW_MENU } ||
                bottomTransportZone.any { it.id == LayoutTokenId.OVERFLOW_MENU } ||
                centerCanvasZone.any { it.id == LayoutTokenId.OVERFLOW_MENU }

        return if (!hasOverflow) {
            copy(
                headerZone = headerZone + CustomLayoutToken(
                    type = LayoutTokenType.ACTION,
                    id = LayoutTokenId.OVERFLOW_MENU,
                    size = TokenSize.M
                )
            )
        } else {
            this
        }
    }
}

/**
 * Factory defaults to seed Mode 5 from Classic Landscape A or B.
 */
object CustomLayoutDefaults {

    fun createLandscapeA(): CustomGridLayout {
        return CustomGridLayout(
            headerZone = listOf(
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.BACK, size = TokenSize.M),
                CustomLayoutToken(type = LayoutTokenType.SPACER, spacerMode = SpacerMode.FIXED_DP, value = 8f),
                CustomLayoutToken(type = LayoutTokenType.STOPPER),
                CustomLayoutToken(type = LayoutTokenType.FURNITURE, id = LayoutTokenId.VIDEO_TITLE),
                CustomLayoutToken(type = LayoutTokenType.SPACER, spacerMode = SpacerMode.ELASTIC_TITLE_COMPRESS, value = 16f),
                CustomLayoutToken(type = LayoutTokenType.STOPPER),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.ASPECT_RATIO, size = TokenSize.M),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.CAST, size = TokenSize.M),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.HW_DECODER, size = TokenSize.M),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.SUBTITLES, size = TokenSize.M),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.BOOKMARK, size = TokenSize.M),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.OVERFLOW_MENU, size = TokenSize.M)
            ),
            leftVerticalStrip = emptyList(),
            rightVerticalStrip = emptyList(),
            toolBubbleZone = listOf(
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.ROTATE, size = TokenSize.S),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.LOOP, size = TokenSize.S),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.SPEED, size = TokenSize.S),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.MUTE, size = TokenSize.S),
                CustomLayoutToken(type = LayoutTokenType.DIVIDER),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.EQUALIZER, size = TokenSize.S),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.PIP, size = TokenSize.S),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.BACKGROUND_PLAY, size = TokenSize.S)
            ),
            belowToolZone = emptyList(),
            centerCanvasZone = listOf(
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.PREV, size = TokenSize.M),
                CustomLayoutToken(type = LayoutTokenType.SPACER, spacerMode = SpacerMode.FIXED_DP, value = 20f),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.PLAY_PAUSE, size = TokenSize.XL),
                CustomLayoutToken(type = LayoutTokenType.SPACER, spacerMode = SpacerMode.FIXED_DP, value = 20f),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.NEXT, size = TokenSize.M)
            ),
            aboveProgressZone = listOf(
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.CHAPTER_PILLS)
            ),
            bottomTransportZone = listOf(
                CustomLayoutToken(type = LayoutTokenType.FURNITURE, id = LayoutTokenId.TIME_ELAPSED),
                CustomLayoutToken(type = LayoutTokenType.SPACER, spacerMode = SpacerMode.FIXED_DP, value = 8f),
                CustomLayoutToken(type = LayoutTokenType.FURNITURE, id = LayoutTokenId.SEEK_BAR),
                CustomLayoutToken(type = LayoutTokenType.SPACER, spacerMode = SpacerMode.FIXED_DP, value = 8f),
                CustomLayoutToken(type = LayoutTokenType.FURNITURE, id = LayoutTokenId.TIME_DURATION)
            ),
            headerButtonStyle = "glass"
        )
    }

    fun createLandscapeB(): CustomGridLayout {
        return CustomGridLayout(
            headerZone = listOf(
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.BACK, size = TokenSize.M),
                CustomLayoutToken(type = LayoutTokenType.SPACER, spacerMode = SpacerMode.FIXED_DP, value = 8f),
                CustomLayoutToken(type = LayoutTokenType.STOPPER),
                CustomLayoutToken(type = LayoutTokenType.FURNITURE, id = LayoutTokenId.VIDEO_TITLE),
                CustomLayoutToken(type = LayoutTokenType.SPACER, spacerMode = SpacerMode.ELASTIC_TITLE_COMPRESS, value = 16f),
                CustomLayoutToken(type = LayoutTokenType.STOPPER),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.ASPECT_RATIO, size = TokenSize.M),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.CAST, size = TokenSize.M),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.HW_DECODER, size = TokenSize.M),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.SUBTITLES, size = TokenSize.M),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.BOOKMARK, size = TokenSize.M),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.OVERFLOW_MENU, size = TokenSize.M)
            ),
            leftVerticalStrip = emptyList(),
            rightVerticalStrip = emptyList(),
            toolBubbleZone = listOf(
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.ROTATE, size = TokenSize.S),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.LOOP, size = TokenSize.S),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.SPEED, size = TokenSize.S),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.MUTE, size = TokenSize.S),
                CustomLayoutToken(type = LayoutTokenType.DIVIDER),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.EQUALIZER, size = TokenSize.S),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.PIP, size = TokenSize.S),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.BACKGROUND_PLAY, size = TokenSize.S)
            ),
            belowToolZone = emptyList(),
            centerCanvasZone = emptyList(), // Clean canvas: collapses to 0dp
            aboveProgressZone = listOf(
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.CHAPTER_PILLS)
            ),
            bottomTransportZone = listOf(
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.LOCK, size = TokenSize.M),
                CustomLayoutToken(type = LayoutTokenType.SPACER, spacerMode = SpacerMode.FIXED_DP, value = 12f),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.PREV, size = TokenSize.M),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.PLAY_PAUSE, size = TokenSize.M),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.NEXT, size = TokenSize.M),
                CustomLayoutToken(type = LayoutTokenType.SPACER, spacerMode = SpacerMode.FLEX_WEIGHT, value = 1f),
                CustomLayoutToken(type = LayoutTokenType.FURNITURE, id = LayoutTokenId.TIME_ELAPSED),
                CustomLayoutToken(type = LayoutTokenType.SPACER, spacerMode = SpacerMode.FIXED_DP, value = 8f),
                CustomLayoutToken(type = LayoutTokenType.FURNITURE, id = LayoutTokenId.SEEK_BAR),
                CustomLayoutToken(type = LayoutTokenType.SPACER, spacerMode = SpacerMode.FIXED_DP, value = 8f),
                CustomLayoutToken(type = LayoutTokenType.FURNITURE, id = LayoutTokenId.TIME_DURATION),
                CustomLayoutToken(type = LayoutTokenType.SPACER, spacerMode = SpacerMode.FIXED_DP, value = 12f),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.ASPECT_RATIO, size = TokenSize.M)
            ),
            headerButtonStyle = "glass"
        )
    }

    fun createMinimalist(): CustomGridLayout {
        return CustomGridLayout(
            headerZone = listOf(
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.BACK, size = TokenSize.M),
                CustomLayoutToken(type = LayoutTokenType.SPACER, spacerMode = SpacerMode.FIXED_DP, value = 8f),
                CustomLayoutToken(type = LayoutTokenType.STOPPER),
                CustomLayoutToken(type = LayoutTokenType.FURNITURE, id = LayoutTokenId.VIDEO_TITLE),
                CustomLayoutToken(type = LayoutTokenType.SPACER, spacerMode = SpacerMode.ELASTIC_TITLE_COMPRESS, value = 16f),
                CustomLayoutToken(type = LayoutTokenType.STOPPER),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.SUBTITLES, size = TokenSize.M),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.OVERFLOW_MENU, size = TokenSize.M)
            ),
            leftVerticalStrip = emptyList(),
            rightVerticalStrip = emptyList(),
            toolBubbleZone = emptyList(),
            belowToolZone = emptyList(),
            centerCanvasZone = emptyList(),
            aboveProgressZone = emptyList(),
            bottomTransportZone = listOf(
                CustomLayoutToken(type = LayoutTokenType.FURNITURE, id = LayoutTokenId.TIME_ELAPSED),
                CustomLayoutToken(type = LayoutTokenType.SPACER, spacerMode = SpacerMode.FIXED_DP, value = 8f),
                CustomLayoutToken(type = LayoutTokenType.FURNITURE, id = LayoutTokenId.SEEK_BAR),
                CustomLayoutToken(type = LayoutTokenType.SPACER, spacerMode = SpacerMode.FIXED_DP, value = 8f),
                CustomLayoutToken(type = LayoutTokenType.FURNITURE, id = LayoutTokenId.TIME_DURATION)
            ),
            headerButtonStyle = "glass"
        )
    }

    fun createOneHanded(): CustomGridLayout {
        return CustomGridLayout(
            headerZone = listOf(
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.BACK, size = TokenSize.M),
                CustomLayoutToken(type = LayoutTokenType.SPACER, spacerMode = SpacerMode.FIXED_DP, value = 8f),
                CustomLayoutToken(type = LayoutTokenType.STOPPER),
                CustomLayoutToken(type = LayoutTokenType.FURNITURE, id = LayoutTokenId.VIDEO_TITLE),
                CustomLayoutToken(type = LayoutTokenType.SPACER, spacerMode = SpacerMode.ELASTIC_TITLE_COMPRESS, value = 16f),
                CustomLayoutToken(type = LayoutTokenType.STOPPER),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.CAST, size = TokenSize.M),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.OVERFLOW_MENU, size = TokenSize.M)
            ),
            leftVerticalStrip = emptyList(),
            rightVerticalStrip = listOf(
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.SPEED, size = TokenSize.S),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.ASPECT_RATIO, size = TokenSize.S),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.ROTATE, size = TokenSize.S),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.MUTE, size = TokenSize.S),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.SCREENSHOT, size = TokenSize.S)
            ),
            toolBubbleZone = emptyList(),
            belowToolZone = emptyList(),
            centerCanvasZone = emptyList(),
            aboveProgressZone = listOf(
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.CHAPTER_PILLS)
            ),
            bottomTransportZone = listOf(
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.LOCK, size = TokenSize.M),
                CustomLayoutToken(type = LayoutTokenType.SPACER, spacerMode = SpacerMode.FIXED_DP, value = 8f),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.PREV, size = TokenSize.M),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.PLAY_PAUSE, size = TokenSize.M),
                CustomLayoutToken(type = LayoutTokenType.ACTION, id = LayoutTokenId.NEXT, size = TokenSize.M),
                CustomLayoutToken(type = LayoutTokenType.SPACER, spacerMode = SpacerMode.FLEX_WEIGHT, value = 1f),
                CustomLayoutToken(type = LayoutTokenType.FURNITURE, id = LayoutTokenId.TIME_ELAPSED),
                CustomLayoutToken(type = LayoutTokenType.SPACER, spacerMode = SpacerMode.FIXED_DP, value = 8f),
                CustomLayoutToken(type = LayoutTokenType.FURNITURE, id = LayoutTokenId.SEEK_BAR),
                CustomLayoutToken(type = LayoutTokenType.SPACER, spacerMode = SpacerMode.FIXED_DP, value = 8f),
                CustomLayoutToken(type = LayoutTokenType.FURNITURE, id = LayoutTokenId.TIME_DURATION)
            ),
            headerButtonStyle = "glass"
        )
    }
}
