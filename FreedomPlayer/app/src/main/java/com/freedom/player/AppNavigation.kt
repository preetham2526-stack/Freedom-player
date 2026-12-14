package com.freedom.player

import androidx.compose.runtime.Immutable
import com.freedom.player.core.data.WatchState

/**
 * Navigation destination models for FreedomPlayer top-level screens.
 */
@Immutable
sealed class Screen {
    /**
     * Main media folder and file browser.
     */
    object Browser : Screen()

    /**
     * Smart Resume confirmation dialog shown when a previous playback position exists.
     */
    data class Resume(
        val title: String,
        val path: String,
        val watchState: WatchState,
        val inPortrait: Boolean = false,
        val inYouTubePortrait: Boolean = false
    ) : Screen()

    /**
     * Active video playback screen.
     */
    data class Player(
        val videoTitle: String,
        val videoPath: String?,
        val startPositionMs: Long = 0L,
        val externalSubtitleUrls: List<String> = emptyList(),
        val startInPortrait: Boolean = false,
        val startInYouTubePortrait: Boolean = false,
        val activeSubtitleTrack: Int? = null,
        val activeSubtitlePath: String? = null,
        val mediaId: Long = -1L,
        val dateModifiedMs: Long = 0L,
        val startPaused: Boolean = false
    ) : Screen()

    /**
     * Application settings and custom layout studio screen.
     */
    data class Settings(
        val openLayoutStudio: Boolean = false,
        val returnToPlayerOnClose: Boolean = false
    ) : Screen()
}
