package com.freedom.player.core.data.model

import kotlinx.serialization.Serializable

@Serializable
data class CustomPlaylist(
    val id: String,
    val name: String,
    val createdAtMs: Long = System.currentTimeMillis(),
    val items: List<PlaylistItem> = emptyList()
)

@Serializable
data class PlaylistItem(
    val title: String,
    val path: String,
    val mediaId: Long = -1L,
    val durationMs: Long = 0L,
    val sizeBytes: Long = 0L,
    val dateModifiedMs: Long = 0L,
    val isPortrait: Boolean = false
)

enum class PlayQueueSource {
    FOLDER,
    PLAYLIST,
    FAVORITES,
    RECENT,
    SELECTION
}

@Serializable
data class PlayQueue(
    val source: PlayQueueSource = PlayQueueSource.FOLDER,
    val sourceId: String = "",
    val sourceTitle: String = "",
    val items: List<PlaylistItem> = emptyList(),
    val currentIndex: Int = 0
)
