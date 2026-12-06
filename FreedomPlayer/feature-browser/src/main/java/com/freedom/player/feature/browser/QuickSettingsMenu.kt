package com.freedom.player.feature.browser

import kotlinx.serialization.Serializable

@Serializable
enum class ViewMode { Tree, Folder, Videos }
@Serializable
enum class LayoutMode { List, Grid }
@Serializable
enum class SortMode { Title, Duration, Date, Size }

@Serializable
data class QuickSettingsState(
    val viewMode: ViewMode = ViewMode.Folder,
    val layoutMode: LayoutMode = LayoutMode.Grid,
    val folderColumns: Int = 3,
    val videoColumns: Int = 3,
    val sortMode: SortMode = SortMode.Date,
    val sortAscending: Boolean = true,
    val showDuration: Boolean = true,
    val showExtension: Boolean = false,
    val showPlayedProgress: Boolean = true,
    val showPath: Boolean = false
)

/**
 * Ordering helper for video lists based on sort state, used by MainActivity for auto-play next.
 */
fun List<MediaFile>.sortedByQuickSettings(state: QuickSettingsState): List<MediaFile> =
    sortedWith(
        when (state.sortMode) {
            SortMode.Title -> compareBy { it.name.lowercase() }
            SortMode.Duration -> compareBy { it.durationMillis }
            SortMode.Date -> compareBy { it.dateAddedMs }
            SortMode.Size -> compareBy { it.sizeBytes }
        }
    ).let { if (state.sortAscending) it else it.reversed() }
