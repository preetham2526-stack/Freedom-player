package com.freedom.player.feature.networkstorage

import android.content.Context
import com.freedom.player.core.network.NetworkPrivacyGate
import com.freedom.player.feature.networkstorage.client.INetworkStorageClient
import com.freedom.player.feature.networkstorage.client.JellyfinStorageClient
import com.freedom.player.feature.networkstorage.client.SmbStorageClient
import com.freedom.player.feature.networkstorage.client.WebDavStorageClient
import com.freedom.player.feature.networkstorage.discovery.NetworkDiscoveryEngine
import com.freedom.player.feature.networkstorage.model.LastPlayedNetworkVideo
import com.freedom.player.feature.networkstorage.model.NetworkServerProfile
import com.freedom.player.feature.networkstorage.model.RemoteMarkAsOption
import com.freedom.player.feature.networkstorage.model.RemoteMediaFolder
import com.freedom.player.feature.networkstorage.model.RemoteMediaItem
import com.freedom.player.feature.networkstorage.model.RemoteWatchState
import com.freedom.player.feature.networkstorage.model.ServerType
import com.freedom.player.feature.networkstorage.security.NetworkCredentialVault
import com.freedom.player.feature.networkstorage.stream.SmbLoopbackStreamServer
import com.freedom.player.feature.networkstorage.stream.WebDavLoopbackStreamServer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentHashMap

class NetworkStorageManager private constructor(context: Context) {

    private val appContext = context.applicationContext
    val vault: NetworkCredentialVault by lazy { NetworkCredentialVault(appContext) }
    private val loopbackStreamServerDelegate = lazy { SmbLoopbackStreamServer() }
    val loopbackStreamServer: SmbLoopbackStreamServer by loopbackStreamServerDelegate
    private val webDavLoopbackStreamServerDelegate = lazy { WebDavLoopbackStreamServer() }
    val webDavLoopbackStreamServer: WebDavLoopbackStreamServer by webDavLoopbackStreamServerDelegate

    val smbClient: SmbStorageClient by lazy { SmbStorageClient(loopbackStreamServer) }
    val webDavClient: WebDavStorageClient by lazy { WebDavStorageClient(webDavLoopbackStreamServer) }
    val jellyfinClient: JellyfinStorageClient by lazy { JellyfinStorageClient() }
    val discoveryEngine: NetworkDiscoveryEngine by lazy { NetworkDiscoveryEngine(appContext) }

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _profiles = MutableStateFlow<List<NetworkServerProfile>>(emptyList())
    val profiles: StateFlow<List<NetworkServerProfile>> = _profiles.asStateFlow()

    @Volatile
    private var profilesLoaded = false
    @Volatile
    private var watchStatesLoaded = false
    private val watchStateLock = Any()

    init {
        ioScope.launch {
            refreshProfiles()
            synchronized(watchStateLock) {
                if (!watchStatesLoaded) {
                    _watchStates.value = loadWatchStates()
                    _lastPlayedVideo.value = loadLastPlayedVideo()
                    watchStatesLoaded = true
                }
            }
        }
    }

    fun stopActiveLoopbackServers() {
        if (loopbackStreamServerDelegate.isInitialized()) {
            loopbackStreamServer.stop()
        }
        if (webDavLoopbackStreamServerDelegate.isInitialized()) {
            webDavLoopbackStreamServer.stop()
        }
    }

    fun refreshProfiles() {
        _profiles.value = vault.getAllProfiles()
        profilesLoaded = true
    }

    private fun ensureProfilesLoaded() {
        if (!profilesLoaded) {
            refreshProfiles()
        }
    }

    fun getProfile(serverId: String): NetworkServerProfile? {
        ensureProfilesLoaded()
        return _profiles.value.find { it.id == serverId }
    }

    fun getCredential(serverId: String): String {
        return vault.getCredential(serverId)
    }

    fun getClient(type: ServerType): INetworkStorageClient {
        return when (type) {
            ServerType.SMB -> smbClient
            ServerType.WEBDAV -> webDavClient
            ServerType.JELLYFIN -> jellyfinClient
        }
    }

    suspend fun testConnection(profile: NetworkServerProfile, credential: String): Result<Boolean> {
        if (!NetworkPrivacyGate.isAllowed()) {
            return Result.failure(IllegalStateException("100% Offline Privacy Mode is active"))
        }
        return getClient(profile.type).testConnection(profile, credential)
    }

    suspend fun saveServer(profile: NetworkServerProfile, credential: String? = null) {
        ensureProfilesLoaded()
        // Always store the permanent password/credential in the vault
        vault.saveProfile(profile, credential)

        // Pre-warm authentication session if Jellyfin
        if (profile.type == ServerType.JELLYFIN && !credential.isNullOrBlank()) {
            jellyfinClient.authenticate(profile, credential)
        }
        refreshProfiles()
    }

    fun deleteServer(serverId: String) {
        ensureProfilesLoaded()
        val cachedVideos = getCachedVideos(serverId)
        vault.deleteProfile(serverId)
        smbClient.invalidateShare(serverId)
        jellyfinClient.invalidateSession(serverId)
        if (loopbackStreamServerDelegate.isInitialized()) {
            loopbackStreamServer.stop()
        }
        if (webDavLoopbackStreamServerDelegate.isInitialized()) {
            webDavLoopbackStreamServer.unregisterServer(serverId)
        }

        folderPrefs.edit()
            .remove("cached_folders_$serverId")
            .remove("cached_videos_$serverId")
            .apply()

        if (cachedVideos.isNotEmpty()) {
            val durEditor = durationPrefs.edit()
            cachedVideos.forEach { durEditor.remove(it.id) }
            durEditor.apply()
            com.freedom.player.feature.networkstorage.thumbnail.NetworkThumbnailLoader.evictItemsCache(appContext, cachedVideos)
        }

        val netEditor = networkPrefs.edit().remove("active_folder_path_$serverId")
        if (getActiveServerId() == serverId) {
            netEditor.remove("active_server_id")
        }

        ensureWatchStatesLoaded()
        synchronized(watchStateLock) {
            val filteredWatchStates = _watchStates.value.filterKeys { !it.startsWith("$serverId:") }
            if (filteredWatchStates.size != _watchStates.value.size) {
                _watchStates.value = filteredWatchStates
                runCatching { netEditor.putString("network_watch_states_json", json.encodeToString(filteredWatchStates)) }
            }

            if (_lastPlayedVideo.value?.serverId == serverId) {
                _lastPlayedVideo.value = null
                netEditor.remove("network_last_played_json")
            }
        }
        netEditor.apply()

        streamMappings.entries.removeIf { it.value.first == serverId }

        refreshProfiles()
        if (_profiles.value.isEmpty()) {
            com.freedom.player.feature.networkstorage.thumbnail.NetworkThumbnailLoader.clearCache(appContext)
        }
    }

    fun togglePinned(serverId: String) {
        val current = getProfile(serverId) ?: return
        val newPinned = !current.isPinnedToMain
        vault.updatePinnedStatus(serverId, newPinned)
        refreshProfiles()
    }

    suspend fun listFiles(serverId: String, remotePath: String, showHidden: Boolean = false): Result<List<RemoteMediaItem>> {
        if (!NetworkPrivacyGate.isAllowed()) {
            return Result.failure(IllegalStateException("100% Offline Privacy Mode is active"))
        }
        val profile = getProfile(serverId) ?: return Result.failure(IllegalArgumentException("Server not found: $serverId"))
        val credential = vault.getCredential(serverId)
        val res = getClient(profile.type).listFiles(profile, credential, remotePath, showHidden)
        if (res.isSuccess) {
            val newlyLoadedVideos = res.getOrDefault(emptyList()).filter { !it.isDirectory }
            if (newlyLoadedVideos.isNotEmpty()) {
                val existing = getCachedVideos(serverId).associateBy { it.path }.toMutableMap()
                newlyLoadedVideos.forEach { existing[it.path] = it }
                saveCachedVideos(serverId, existing.values.toList())
            }
        }
        return res
    }

    private val json = Json { ignoreUnknownKeys = true }
    private val folderPrefs by lazy {
        appContext.getSharedPreferences("freedom_remote_folders_cache", Context.MODE_PRIVATE)
    }
    private val durationPrefs by lazy {
        appContext.getSharedPreferences("freedom_remote_durations_cache", Context.MODE_PRIVATE)
    }

    fun getItemDuration(itemId: String): Long {
        return durationPrefs.getLong(itemId, 0L)
    }

    fun saveItemDuration(itemId: String, durationMs: Long) {
        if (durationMs > 0L) {
            durationPrefs.edit().putLong(itemId, durationMs).apply()
        }
    }

    fun getCachedFolders(serverId: String): List<RemoteMediaFolder> {
        val raw = folderPrefs.getString("cached_folders_$serverId", null) ?: return emptyList()
        val list = runCatching { json.decodeFromString<List<RemoteMediaFolder>>(raw) }.getOrDefault(emptyList())
        if (list.any { it.name.matches(Regex("^[0-9a-fA-F]{32}$")) }) {
            return emptyList()
        }
        return list
    }

    fun saveCachedFolders(serverId: String, folders: List<RemoteMediaFolder>) {
        val encoded = runCatching { json.encodeToString(folders) }.getOrNull() ?: return
        folderPrefs.edit().putString("cached_folders_$serverId", encoded).apply()
    }

    fun getCachedVideos(serverId: String): List<RemoteMediaItem> {
        val raw = folderPrefs.getString("cached_videos_$serverId", null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<RemoteMediaItem>>(raw) }.getOrDefault(emptyList())
    }

    fun saveCachedVideos(serverId: String, videos: List<RemoteMediaItem>) {
        val encoded = runCatching { json.encodeToString(videos) }.getOrNull() ?: return
        folderPrefs.edit().putString("cached_videos_$serverId", encoded).apply()
    }

    suspend fun scanFoldersWithVideos(serverId: String, forceRefresh: Boolean = false): Result<List<RemoteMediaFolder>> = withContext(Dispatchers.IO) {
        if (!NetworkPrivacyGate.isAllowed()) {
            return@withContext Result.failure(IllegalStateException("100% Offline Privacy Mode is active"))
        }
        val profile = getProfile(serverId) ?: return@withContext Result.failure(IllegalArgumentException("Server not found: $serverId"))
        val credential = vault.getCredential(serverId)

        if (!forceRefresh) {
            val cached = getCachedFolders(serverId)
            if (cached.isNotEmpty()) {
                return@withContext Result.success(cached)
            }
        }

        runCatching {
            val discovered = mutableListOf<RemoteMediaFolder>()
            val allDiscoveredVideos = mutableListOf<RemoteMediaItem>()
            val visitedPaths = mutableSetOf<String>()
            val queue = ArrayDeque<String>()
            val dirNames = mutableMapOf<String, String>()

            val rootPath = if (profile.type == ServerType.SMB) {
                profile.pathOrShare.trim().removePrefix("/").removePrefix("\\").replace("/", "\\")
            } else {
                profile.pathOrShare.trim().ifBlank { "/" }
            }
            queue.add(rootPath)

            var scannedDirs = 0
            val maxDirs = 120
            val client = getClient(profile.type)
            var isRootBatch = true

            coroutineScope {
                while (queue.isNotEmpty() && scannedDirs < maxDirs) {
                    val batch = mutableListOf<String>()
                    while (queue.isNotEmpty() && batch.size < 6 && scannedDirs + batch.size < maxDirs) {
                        val next = queue.removeFirst()
                        if (visitedPaths.add(next)) {
                            batch.add(next)
                        }
                    }
                    if (batch.isEmpty()) break
                    scannedDirs += batch.size

                    val batchResults = batch.map { path ->
                        async { path to client.listFiles(profile, credential, path, showHidden = false) }
                    }.awaitAll()

                    for ((currentPath, listRes) in batchResults) {
                        if (listRes.isFailure) {
                            if (isRootBatch) {
                                throw (listRes.exceptionOrNull() ?: IllegalStateException("Failed to list $currentPath"))
                            }
                            continue
                        }
                        val items = listRes.getOrDefault(emptyList())
                        val videos = items.filter { !it.isDirectory }
                        val subDirs = items.filter { it.isDirectory }

                        for (dir in subDirs) {
                            if (dir.name.isNotBlank()) {
                                dirNames[dir.path] = dir.name
                            }
                        }

                        if (videos.isNotEmpty()) {
                            allDiscoveredVideos.addAll(videos)
                            val rawName = currentPath.trimEnd('/', '\\').substringAfterLast('/').substringAfterLast('\\')
                            val candidateName = dirNames[currentPath] ?: rawName.ifBlank { profile.name }
                            val folderName = if (candidateName.matches(Regex("^[0-9a-fA-F]{32}$"))) {
                                profile.name
                            } else {
                                candidateName
                            }
                            discovered.add(
                                RemoteMediaFolder(
                                    id = currentPath,
                                    serverId = serverId,
                                    name = folderName,
                                    path = currentPath,
                                    videoCount = videos.size,
                                    storageLabel = "${profile.type.name} • ${profile.name}",
                                    dateModifiedMs = videos.maxOfOrNull { it.dateModifiedMs } ?: 0L
                                )
                            )
                        }

                        for (dir in subDirs) {
                            val name = dir.name.trim()
                            if (name.startsWith(".") || name.startsWith("$") ||
                                name.equals("System Volume Information", ignoreCase = true) ||
                                name.equals("#recycle", ignoreCase = true) ||
                                name.equals("@eaDir", ignoreCase = true)
                            ) {
                                continue
                            }
                            if (!visitedPaths.contains(dir.path)) {
                                queue.add(dir.path)
                            }
                        }
                    }
                    isRootBatch = false
                }
            }

            if (discovered.isEmpty()) {
                val rootRes = getClient(profile.type).listFiles(profile, credential, rootPath, showHidden = false)
                val rootItems = rootRes.getOrDefault(emptyList())
                val rootVideos = rootItems.filter { !it.isDirectory }
                if (rootVideos.isNotEmpty()) {
                    allDiscoveredVideos.addAll(rootVideos)
                    discovered.add(
                        RemoteMediaFolder(
                            id = rootPath,
                            serverId = serverId,
                            name = profile.name,
                            path = rootPath,
                            videoCount = rootVideos.size,
                            storageLabel = "${profile.type.name} • ${profile.name}",
                            dateModifiedMs = rootVideos.maxOfOrNull { it.dateModifiedMs } ?: 0L
                        )
                    )
                }
            }

            saveCachedFolders(serverId, discovered)
            saveCachedVideos(serverId, allDiscoveredVideos)
            discovered
        }
    }

    suspend fun resolveStreamUri(item: RemoteMediaItem): Result<String> {
        if (!NetworkPrivacyGate.isAllowed()) {
            return Result.failure(IllegalStateException("100% Offline Privacy Mode is active"))
        }
        val profile = getProfile(item.serverId) ?: return Result.failure(IllegalArgumentException("Server not found: ${item.serverId}"))
        val credential = vault.getCredential(item.serverId)
        return getClient(profile.type).resolveStreamUri(profile, credential, item)
    }

    private val streamSubtitleMappings = ConcurrentHashMap<String, List<String>>()

    fun registerStreamSubtitles(streamUri: String, subtitleUrls: List<String>) {
        if (subtitleUrls.isNotEmpty()) {
            streamSubtitleMappings[streamUri] = subtitleUrls
        }
    }

    fun consumeStreamSubtitles(streamUri: String): List<String> {
        return streamSubtitleMappings.remove(streamUri) ?: emptyList()
    }

    suspend fun resolveSubtitleUris(item: RemoteMediaItem): List<String> {
        if (!NetworkPrivacyGate.isAllowed() || item.externalSubtitleUrls.isEmpty()) return emptyList()
        val profile = getProfile(item.serverId) ?: return emptyList()
        if (profile.type == ServerType.JELLYFIN) {
            return item.externalSubtitleUrls
        }
        val credential = vault.getCredential(item.serverId)
        val client = getClient(profile.type)
        return item.externalSubtitleUrls.mapNotNull { subPath ->
            val subName = subPath.substringAfterLast('/').substringAfterLast('\\')
            val subItem = item.copy(
                id = "${profile.id}:sub:$subPath",
                name = subName,
                path = subPath,
                isDirectory = false
            )
            client.resolveStreamUri(profile, credential, subItem).getOrNull()
        }
    }

    suspend fun deleteItem(profile: NetworkServerProfile, item: RemoteMediaItem): Result<Boolean> {
        if (!NetworkPrivacyGate.isAllowed()) {
            return Result.failure(IllegalStateException("100% Offline Privacy Mode is active"))
        }
        val credential = vault.getCredential(profile.id)
        val res = getClient(profile.type).deleteItem(profile, credential, item)
        if (res.isSuccess) {
            val remainingVideos = getCachedVideos(profile.id).filterNot { it.id == item.id || it.path == item.path }
            saveCachedVideos(profile.id, remainingVideos)
            com.freedom.player.feature.networkstorage.thumbnail.NetworkThumbnailLoader.evictItemsCache(appContext, listOf(item))
            if (item.isDirectory) {
                saveCachedFolders(profile.id, getCachedFolders(profile.id).filterNot { it.path == item.path })
            }
        }
        return res
    }

    suspend fun renameItem(profile: NetworkServerProfile, item: RemoteMediaItem, newName: String): Result<Boolean> {
        if (!NetworkPrivacyGate.isAllowed()) {
            return Result.failure(IllegalStateException("100% Offline Privacy Mode is active"))
        }
        val credential = vault.getCredential(profile.id)
        val res = getClient(profile.type).renameItem(profile, credential, item, newName)
        if (res.isSuccess) {
            if (item.isDirectory) {
                val sep = if (item.path.contains('\\')) '\\' else '/'
                val parentPath = item.path.trimEnd('/', '\\').substringBeforeLast(sep, "")
                val newFolderPath = if (parentPath.isBlank()) newName else "$parentPath$sep$newName"
                val updatedFolders = getCachedFolders(profile.id).map { folder ->
                    if (folder.path == item.path || folder.id == item.id) {
                        folder.copy(id = newFolderPath, name = newName, path = newFolderPath)
                    } else if (folder.path.startsWith("${item.path}$sep")) {
                        val suffix = folder.path.removePrefix(item.path)
                        val shifted = "$newFolderPath$suffix"
                        folder.copy(id = shifted, path = shifted)
                    } else folder
                }
                saveCachedFolders(profile.id, updatedFolders)

                val updatedVideos = getCachedVideos(profile.id).map { video ->
                    if (video.path.startsWith("${item.path}$sep")) {
                        val suffix = video.path.removePrefix(item.path)
                        val shifted = "$newFolderPath$suffix"
                        video.copy(id = shifted, path = shifted)
                    } else video
                }
                saveCachedVideos(profile.id, updatedVideos)
            } else {
                val updatedVideos = getCachedVideos(profile.id).map {
                    if (it.id == item.id || it.path == item.path) it.copy(name = newName) else it
                }
                saveCachedVideos(profile.id, updatedVideos)
            }
        }
        return res
    }

    private val networkPrefs by lazy {
        appContext.getSharedPreferences("network_browser_prefs", Context.MODE_PRIVATE)
    }

    fun getActiveServerId(): String? = networkPrefs.getString("active_server_id", null)
    fun setActiveServerId(id: String?) {
        networkPrefs.edit().putString("active_server_id", id).apply()
    }

    fun getActiveFolderPath(serverId: String): String? = networkPrefs.getString("active_folder_path_$serverId", null)
    fun setActiveFolderPath(serverId: String, path: String?) {
        networkPrefs.edit().putString("active_folder_path_$serverId", path).apply()
    }

    fun clearActiveBrowsingState() {
        Companion.clearActiveBrowsingState(appContext)
    }

    private fun ensureWatchStatesLoaded() {
        if (!watchStatesLoaded) {
            synchronized(watchStateLock) {
                if (!watchStatesLoaded) {
                    _watchStates.value = loadWatchStates()
                    _lastPlayedVideo.value = loadLastPlayedVideo()
                    watchStatesLoaded = true
                }
            }
        }
    }

    private val streamMappings = ConcurrentHashMap<String, Triple<String, String, String>>()

    fun registerStreamMapping(streamUri: String, serverId: String, remotePath: String, title: String) {
        streamMappings[streamUri] = Triple(serverId, remotePath, title)
    }

    private fun loadWatchStates(): Map<String, RemoteWatchState> {
        val raw = networkPrefs.getString("network_watch_states_json", null) ?: return emptyMap()
        return try {
            json.decodeFromString<Map<String, RemoteWatchState>>(raw)
                .filterKeys { !it.startsWith("https:") && !it.startsWith("http:") }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun loadLastPlayedVideo(): LastPlayedNetworkVideo? {
        val raw = networkPrefs.getString("network_last_played_json", null) ?: return null
        return try {
            val loaded = json.decodeFromString<LastPlayedNetworkVideo>(raw)
            if (loaded.serverId == "https" || loaded.serverId == "http") null else loaded
        } catch (_: Exception) {
            null
        }
    }

    private val _watchStates = MutableStateFlow<Map<String, RemoteWatchState>>(emptyMap())
    val watchStates: StateFlow<Map<String, RemoteWatchState>> = _watchStates.asStateFlow()

    private val _lastPlayedVideo = MutableStateFlow<LastPlayedNetworkVideo?>(null)
    val lastPlayedVideo: StateFlow<LastPlayedNetworkVideo?> = _lastPlayedVideo.asStateFlow()

    fun getWatchState(serverId: String, remotePath: String): RemoteWatchState? {
        ensureWatchStatesLoaded()
        return _watchStates.value["$serverId:$remotePath"]
    }

    fun getWatchStateForUri(streamUriOrKey: String): RemoteWatchState? {
        val mapping = streamMappings[streamUriOrKey]
        if (mapping != null) {
            return getWatchState(mapping.first, mapping.second)
        }
        if (streamUriOrKey.contains(":")) {
            val sId = streamUriOrKey.substringBefore(":")
            val rPath = streamUriOrKey.substringAfter(":")
            return getWatchState(sId, rPath)
        }
        return null
    }

    fun recordPlaybackStartedForUri(streamUriOrKey: String, durationMs: Long = 0L) {
        val mapping = streamMappings[streamUriOrKey]
        if (mapping != null) {
            recordPlaybackStarted(mapping.first, mapping.second, mapping.third, durationMs)
        } else if (
            streamUriOrKey.contains(":") &&
            !streamUriOrKey.startsWith("http://", ignoreCase = true) &&
            !streamUriOrKey.startsWith("https://", ignoreCase = true)
        ) {
            val sId = streamUriOrKey.substringBefore(":")
            val rPath = streamUriOrKey.substringAfter(":")
            recordPlaybackStarted(sId, rPath, rPath.substringAfterLast('/'), durationMs)
        }
    }

    fun recordPlaybackStarted(serverId: String, remotePath: String, title: String, durationMs: Long) {
        ensureWatchStatesLoaded()
        synchronized(watchStateLock) {
            val key = "$serverId:$remotePath"
            val existing = _watchStates.value[key]
            val updated = (existing ?: RemoteWatchState()).copy(
                lastPlayedAtMs = System.currentTimeMillis(),
                durationMs = if (durationMs > 0) durationMs else (existing?.durationMs ?: 0L),
                title = title.ifBlank { existing?.title ?: "" }
            )
            val newMap = _watchStates.value.toMutableMap()
            newMap[key] = updated
            _watchStates.value = newMap

            val lp = LastPlayedNetworkVideo(
                serverId = serverId,
                remotePath = remotePath,
                title = title,
                positionMs = updated.positionMs,
                durationMs = updated.durationMs,
                timestamp = System.currentTimeMillis()
            )
            _lastPlayedVideo.value = lp

            savePersistedStates(newMap, lp)
        }
    }

    fun recordWatchState(streamUriOrKey: String, positionMs: Long, durationMs: Long, isFinished: Boolean) {
        val mapping = streamMappings[streamUriOrKey]
        val (serverId, remotePath, title) = if (mapping != null) {
            mapping
        } else if (
            streamUriOrKey.contains(":") &&
            !streamUriOrKey.startsWith("http://", ignoreCase = true) &&
            !streamUriOrKey.startsWith("https://", ignoreCase = true)
        ) {
            val sId = streamUriOrKey.substringBefore(":")
            val rPath = streamUriOrKey.substringAfter(":")
            Triple(sId, rPath, rPath.substringAfterLast('/'))
        } else {
            return
        }

        ensureWatchStatesLoaded()
        synchronized(watchStateLock) {
            val key = "$serverId:$remotePath"
            val existing = _watchStates.value[key]
            val finalDur = if (durationMs > 0) durationMs else (existing?.durationMs ?: 0L)
            val updated = RemoteWatchState(
                positionMs = if (isFinished) 0L else positionMs,
                durationMs = finalDur,
                lastPlayedAtMs = System.currentTimeMillis(),
                isFinished = isFinished,
                title = title.ifBlank { existing?.title ?: "" }
            )
            val newMap = _watchStates.value.toMutableMap()
            newMap[key] = updated
            _watchStates.value = newMap

            val lp = LastPlayedNetworkVideo(
                serverId = serverId,
                remotePath = remotePath,
                title = title,
                positionMs = updated.positionMs,
                durationMs = updated.durationMs,
                timestamp = System.currentTimeMillis()
            )
            _lastPlayedVideo.value = lp

            savePersistedStates(newMap, lp)
        }
    }

    fun clearAllWatchStates() {
        synchronized(watchStateLock) {
            watchStatesLoaded = true
            _watchStates.value = emptyMap()
            _lastPlayedVideo.value = null
            val editor = networkPrefs.edit()
            editor.remove("network_watch_states_json")
            editor.remove("network_last_played_json")
            editor.apply()
        }
    }

    /**
     * Clears cached directory/video scan metadata, duration cache, active navigation state,
     * stops active loopback stream servers, and evicts network thumbnail RAM + disk caches.
     */
    fun clearNetworkCacheAndMemory() {
        stopActiveLoopbackServers()
        val editor = networkPrefs.edit()
        val cachePrefixes = listOf(
            "cached_folders_",
            "cached_videos_",
            "duration_",
            "active_folder_path_"
        )
        networkPrefs.all.keys.forEach { key ->
            if (key == "active_server_id" || cachePrefixes.any { key.startsWith(it) }) {
                editor.remove(key)
            }
        }
        editor.apply()
        com.freedom.player.feature.networkstorage.thumbnail.NetworkThumbnailLoader.clearCache(appContext)
    }

    /**
     * Resets all per-server and per-folder Network Storage view, column, sort, and group-by preferences.
     */
    fun resetNetworkViewPreferences() {
        com.freedom.player.feature.networkstorage.ui.RemoteBrowserViewPrefs(appContext).resetAll()
    }

    fun resetAllRecentHistory() {
        ensureWatchStatesLoaded()
        synchronized(watchStateLock) {
            val current = _watchStates.value
            val updated = current.mapValues { (_, ws) -> ws.copy(lastPlayedAtMs = 0L) }
            _watchStates.value = updated
            _lastPlayedVideo.value = null
            savePersistedStates(updated, null)
        }
    }

    fun removeVideoFromRecents(serverId: String, remotePath: String) {
        ensureWatchStatesLoaded()
        synchronized(watchStateLock) {
            val key = "$serverId:$remotePath"
            val current = _watchStates.value.toMutableMap()
            val existing = current[key]
            if (existing != null) {
                current[key] = existing.copy(lastPlayedAtMs = 0L)
                _watchStates.value = current
            }
            if (_lastPlayedVideo.value?.serverId == serverId && _lastPlayedVideo.value?.remotePath == remotePath) {
                _lastPlayedVideo.value = null
            }
            savePersistedStates(current, _lastPlayedVideo.value)
        }
    }

    fun removeVideoFromWatchStates(serverId: String, remotePath: String) {
        ensureWatchStatesLoaded()
        synchronized(watchStateLock) {
            val key = "$serverId:$remotePath"
            val newMap = _watchStates.value.toMutableMap()
            newMap.remove(key)
            _watchStates.value = newMap
            if (_lastPlayedVideo.value?.serverId == serverId && _lastPlayedVideo.value?.remotePath == remotePath) {
                _lastPlayedVideo.value = null
            }
            savePersistedStates(newMap, _lastPlayedVideo.value)
        }
    }

    fun getRecentNetworkVideos(limit: Int = 100): List<Pair<RemoteMediaItem, RemoteWatchState>> {
        val currentStates = _watchStates.value
        val recentEntries = currentStates.entries
            .filter {
                !it.key.startsWith("https:", ignoreCase = true) &&
                    !it.key.startsWith("http:", ignoreCase = true) &&
                    it.value.lastPlayedAtMs > 0L
            }
            .sortedByDescending { it.value.lastPlayedAtMs }
            .take(limit)

        val result = mutableListOf<Pair<RemoteMediaItem, RemoteWatchState>>()
        val cachedByServer = mutableMapOf<String, Map<String, RemoteMediaItem>>()

        for (entry in recentEntries) {
            val key = entry.key
            val serverId = key.substringBefore(":")
            val remotePath = key.substringAfter(":")
            val serverVideos = cachedByServer.getOrPut(serverId) {
                getCachedVideos(serverId).associateBy { it.path }
            }
            val profile = getProfile(serverId)
            val item = serverVideos[remotePath] ?: RemoteMediaItem(
                id = remotePath,
                serverId = serverId,
                serverType = profile?.type ?: ServerType.SMB,
                name = entry.value.title.ifBlank {
                    if (serverId == "youtube") "YouTube Video"
                    else remotePath.trimEnd('/', '\\').substringAfterLast('/').substringAfterLast('\\')
                },
                path = remotePath,
                durationMs = entry.value.durationMs
            )
            result.add(Pair(item, entry.value))
        }
        return result
    }

    fun markFolderWatchState(serverId: String, folderPath: String, option: RemoteMarkAsOption) {
        ensureWatchStatesLoaded()
        synchronized(watchStateLock) {
            val allVideos = getCachedVideos(serverId).filter {
                it.path.startsWith(folderPath) || it.path.substringBeforeLast('/') == folderPath || it.path == folderPath
            }
            val newMap = _watchStates.value.toMutableMap()
            val now = System.currentTimeMillis()

            allVideos.forEach { video ->
                val key = "$serverId:${video.path}"
                when (option) {
                    RemoteMarkAsOption.Finished -> {
                        newMap[key] = RemoteWatchState(
                            positionMs = video.durationMs,
                            durationMs = video.durationMs,
                            lastPlayedAtMs = now,
                            isFinished = true
                        )
                    }
                    RemoteMarkAsOption.New -> {
                        newMap[key] = RemoteWatchState(
                            positionMs = 0L,
                            durationMs = video.durationMs,
                            lastPlayedAtMs = 0L,
                            isFinished = false
                        )
                    }
                    RemoteMarkAsOption.None -> {
                        newMap.remove(key)
                    }
                    RemoteMarkAsOption.LastPlayed -> {
                        val existing = newMap[key]
                        newMap[key] = (existing ?: RemoteWatchState()).copy(
                            lastPlayedAtMs = now,
                            durationMs = if (video.durationMs > 0) video.durationMs else (existing?.durationMs ?: 0L)
                        )
                    }
                }
            }

            if (option == RemoteMarkAsOption.LastPlayed && allVideos.isNotEmpty()) {
                val target = allVideos.first()
                val lp = LastPlayedNetworkVideo(
                    serverId = serverId,
                    remotePath = target.path,
                    title = target.name,
                    positionMs = newMap["$serverId:${target.path}"]?.positionMs ?: 0L,
                    durationMs = target.durationMs,
                    timestamp = now
                )
                _lastPlayedVideo.value = lp
            } else if (option == RemoteMarkAsOption.None) {
                val currentLp = _lastPlayedVideo.value
                if (currentLp != null && (currentLp.serverId == serverId && allVideos.any { it.path == currentLp.remotePath })) {
                    _lastPlayedVideo.value = null
                }
            }

            _watchStates.value = newMap
            savePersistedStates(newMap, _lastPlayedVideo.value)
        }
    }

    fun markVideosWatchState(serverId: String, videos: List<RemoteMediaItem>, option: RemoteMarkAsOption) {
        ensureWatchStatesLoaded()
        synchronized(watchStateLock) {
            val newMap = _watchStates.value.toMutableMap()
            val now = System.currentTimeMillis()

            videos.forEach { video ->
                val key = "$serverId:${video.path}"
                when (option) {
                    RemoteMarkAsOption.Finished -> {
                        newMap[key] = RemoteWatchState(
                            positionMs = video.durationMs,
                            durationMs = video.durationMs,
                            lastPlayedAtMs = now,
                            isFinished = true
                        )
                    }
                    RemoteMarkAsOption.New -> {
                        newMap[key] = RemoteWatchState(
                            positionMs = 0L,
                            durationMs = video.durationMs,
                            lastPlayedAtMs = 0L,
                            isFinished = false
                        )
                    }
                    RemoteMarkAsOption.None -> {
                        newMap.remove(key)
                    }
                    RemoteMarkAsOption.LastPlayed -> {
                        val existing = newMap[key]
                        newMap[key] = (existing ?: RemoteWatchState()).copy(
                            lastPlayedAtMs = now,
                            durationMs = if (video.durationMs > 0) video.durationMs else (existing?.durationMs ?: 0L)
                        )
                    }
                }
            }

            if (option == RemoteMarkAsOption.LastPlayed && videos.isNotEmpty()) {
                val target = videos.first()
                val lp = LastPlayedNetworkVideo(
                    serverId = serverId,
                    remotePath = target.path,
                    title = target.name,
                    positionMs = newMap["$serverId:${target.path}"]?.positionMs ?: 0L,
                    durationMs = target.durationMs,
                    timestamp = now
                )
                _lastPlayedVideo.value = lp
            } else if (option == RemoteMarkAsOption.None) {
                val currentLp = _lastPlayedVideo.value
                if (currentLp != null && (currentLp.serverId == serverId && videos.any { it.path == currentLp.remotePath })) {
                    _lastPlayedVideo.value = null
                }
            }

            _watchStates.value = newMap
            savePersistedStates(newMap, _lastPlayedVideo.value)
        }
    }

    fun getPinnedFolders(serverId: String): Set<String> {
        val raw = folderPrefs.getStringSet("pinned_folders_$serverId", emptySet()) ?: emptySet()
        return raw.toSet()
    }

    fun togglePinnedFolder(serverId: String, folderPath: String): Boolean {
        val current = getPinnedFolders(serverId).toMutableSet()
        val isNowPinned = if (current.contains(folderPath)) {
            current.remove(folderPath)
            false
        } else {
            current.add(folderPath)
            true
        }
        folderPrefs.edit().putStringSet("pinned_folders_$serverId", current).apply()
        return isNowPinned
    }

    fun getFavoriteVideos(serverId: String): Set<String> {
        val raw = folderPrefs.getStringSet("remote_favorites_$serverId", emptySet()) ?: emptySet()
        return raw.toSet()
    }

    fun toggleFavoriteVideo(serverId: String, videoPath: String): Boolean {
        val current = getFavoriteVideos(serverId).toMutableSet()
        val isNowFav = if (current.contains(videoPath)) {
            current.remove(videoPath)
            false
        } else {
            current.add(videoPath)
            true
        }
        folderPrefs.edit().putStringSet("remote_favorites_$serverId", current).apply()
        return isNowFav
    }

    fun getFolderUnplayedCount(serverId: String, folderPath: String, totalVideosInFolder: Int): Int {
        ensureWatchStatesLoaded()
        val videos = getCachedVideos(serverId).filter {
            it.path.startsWith(folderPath) || it.path.substringBeforeLast('/') == folderPath
        }
        if (videos.isEmpty()) return totalVideosInFolder
        val wStates = _watchStates.value
        val unplayed = videos.count { v ->
            val ws = wStates["$serverId:${v.path}"]
            ws == null || (!ws.isFinished && ws.positionMs == 0L)
        }
        return unplayed
    }

    private fun savePersistedStates(watchMap: Map<String, RemoteWatchState>, lp: LastPlayedNetworkVideo?) {
        try {
            val editor = networkPrefs.edit()
            editor.putString("network_watch_states_json", json.encodeToString(watchMap))
            if (lp != null) {
                editor.putString("network_last_played_json", json.encodeToString(lp))
            } else {
                editor.remove("network_last_played_json")
            }
            editor.apply()
        } catch (_: Exception) {}
    }

    companion object {
        @Volatile
        private var instance: NetworkStorageManager? = null

        fun clearActiveBrowsingState(context: Context) {
            val prefs = context.applicationContext.getSharedPreferences("network_browser_prefs", Context.MODE_PRIVATE)
            val editor = prefs.edit().remove("active_server_id")
            prefs.all.keys.filter { it.startsWith("active_folder_path_") }.forEach {
                editor.remove(it)
            }
            editor.apply()
        }

        fun getInstance(context: Context): NetworkStorageManager {
            return instance ?: synchronized(this) {
                instance ?: NetworkStorageManager(context).also { instance = it }
            }
        }
    }
}
