package com.freedom.player.feature.networkstorage.client

import com.freedom.player.feature.networkstorage.model.NetworkServerProfile
import com.freedom.player.feature.networkstorage.model.RemoteMediaItem

interface INetworkStorageClient {
    suspend fun testConnection(profile: NetworkServerProfile, credential: String): Result<Boolean>
    suspend fun listFiles(
        profile: NetworkServerProfile,
        credential: String,
        remotePath: String,
        showHidden: Boolean = false
    ): Result<List<RemoteMediaItem>>
    suspend fun resolveStreamUri(profile: NetworkServerProfile, credential: String, item: RemoteMediaItem): Result<String>

    suspend fun deleteItem(profile: NetworkServerProfile, credential: String, item: RemoteMediaItem): Result<Boolean> {
        return Result.failure(UnsupportedOperationException("Deletion not supported for ${profile.type}"))
    }

    suspend fun renameItem(profile: NetworkServerProfile, credential: String, item: RemoteMediaItem, newName: String): Result<Boolean> {
        return Result.failure(UnsupportedOperationException("Renaming not supported for ${profile.type}"))
    }
}
