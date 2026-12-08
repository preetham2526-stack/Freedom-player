package com.freedom.player.feature.networkstorage.model

import kotlinx.serialization.Serializable

@Serializable
enum class ServerType {
    SMB,
    WEBDAV,
    JELLYFIN
}

@Serializable
data class NetworkServerProfile(
    val id: String,
    val name: String,
    val type: ServerType,
    val host: String,
    val port: Int,
    val pathOrShare: String = "",
    val username: String = "",
    val isAnonymous: Boolean = false,
    val useSsl: Boolean = false,
    val isPinnedToMain: Boolean = false,
    val lastConnectedMs: Long = 0L
) {
    val defaultPort: Int
        get() = when (type) {
            ServerType.SMB -> 445
            ServerType.WEBDAV -> if (useSsl) 443 else 80
            ServerType.JELLYFIN -> if (useSsl) 8920 else 8096
        }

    val displayAddress: String
        get() = if (port > 0) "$host:$port" else host
}

@Serializable
data class RemoteMediaItem(
    val id: String,
    val serverId: String = "",
    val serverType: ServerType = ServerType.SMB,
    val name: String,
    val path: String,
    val sizeBytes: Long = 0L,
    val durationMs: Long = 0L,
    val dateModifiedMs: Long = 0L,
    val isDirectory: Boolean = false,
    val mimeType: String? = null,
    val streamUri: String = "",
    val thumbnailUri: String? = null,
    val overview: String? = null,
    val year: Int? = null,
    val rating: Float? = null,
    val containerExtension: String = "",
    val childCount: Int = 0,
    val externalSubtitleUrls: List<String> = emptyList()
) {
    val remotePath: String get() = path
}

@Serializable
data class RemoteMediaFolder(
    val id: String,
    val serverId: String,
    val name: String,
    val path: String,
    val videoCount: Int,
    val storageLabel: String? = null,
    val dateModifiedMs: Long = 0L
) {
    val remotePath: String get() = path
}

@Serializable
data class RemoteWatchState(
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val lastPlayedAtMs: Long = 0L,
    val isFinished: Boolean = false,
    val title: String = ""
)

@Serializable
data class LastPlayedNetworkVideo(
    val serverId: String,
    val remotePath: String,
    val title: String,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val timestamp: Long = 0L
)

enum class RemoteMarkAsOption {
    Finished,
    New,
    LastPlayed,
    None
}
