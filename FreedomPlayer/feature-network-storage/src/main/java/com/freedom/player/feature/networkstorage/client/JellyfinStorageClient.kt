package com.freedom.player.feature.networkstorage.client

import com.freedom.player.core.network.NetworkPrivacyGate
import com.freedom.player.feature.networkstorage.model.NetworkServerProfile
import com.freedom.player.feature.networkstorage.model.RemoteMediaItem
import com.freedom.player.feature.networkstorage.model.ServerType
import com.freedom.player.feature.networkstorage.util.NetworkErrorSanitizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class JellyfinStorageClient : INetworkStorageClient {

    private val client = com.freedom.player.core.network.NetworkPrivacyHttp.newClientBuilder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    // Cache of active session details: profile.id -> (AccessToken, UserId)
    private val authSessions = ConcurrentHashMap<String, Pair<String, String>>()

    fun invalidateSession(profileId: String) {
        authSessions.remove(profileId)
    }

    override suspend fun testConnection(profile: NetworkServerProfile, credential: String): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            NetworkPrivacyGate.assertAllowed("Jellyfin testConnection")
            val baseUrl = buildBaseUrl(profile)
            val infoReq = Request.Builder()
                .url("$baseUrl/System/Info/Public")
                .get()
                .build()

            val response = client.newCall(infoReq).execute()
            val code = response.code
            response.close()

            if (code !in 200..299) {
                throw IllegalStateException("Jellyfin server is unreachable (HTTP $code)")
            }

            // If username or password is provided, verify authentication as well
            if (profile.username.isNotBlank() || credential.isNotBlank()) {
                val authRes = authenticate(profile, credential)
                if (authRes.isFailure) {
                    throw authRes.exceptionOrNull() ?: IllegalStateException("Invalid Jellyfin username or password")
                }
            }
            true
        }.fold(
            onSuccess = { Result.success(it) },
            onFailure = { Result.failure(Exception(NetworkErrorSanitizer.sanitize(it))) }
        )
    }

    suspend fun authenticate(profile: NetworkServerProfile, passwordOrToken: String): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        NetworkPrivacyGate.assertAllowed("Jellyfin authenticate")
        runCatching {
            val baseUrl = buildBaseUrl(profile)
            val authUrl = "$baseUrl/Users/AuthenticateByName"

            val jsonBody = JSONObject().apply {
                put("Username", profile.username.trim())
                put("Pw", passwordOrToken)
            }.toString().toRequestBody("application/json; charset=utf-8".toMediaType())

            val authHeader = "MediaBrowser Client=\"FreedomPlayer\", Device=\"Android\", DeviceId=\"freedom-${profile.id}\", Version=\"1.0.0\", Token=\"\""

            val request = Request.Builder()
                .url(authUrl)
                .header("Authorization", authHeader)
                .header("Content-Type", "application/json")
                .post(jsonBody)
                .build()

            val response = client.newCall(request).execute()
            val code = response.code
            val bodyString = response.body?.string().orEmpty()
            response.close()

            if (code == 401) {
                throw IllegalStateException("Invalid Jellyfin username or password")
            } else if (code !in 200..299) {
                throw IllegalStateException("Jellyfin authentication returned HTTP $code")
            }

            val json = JSONObject(bodyString)
            val accessToken = json.getString("AccessToken")
            val userId = json.getJSONObject("User").getString("Id")
            val session = Pair(accessToken, userId)
            authSessions[profile.id] = session
            session
        }.fold(
            onSuccess = { Result.success(it) },
            onFailure = { Result.failure(Exception(NetworkErrorSanitizer.sanitize(it))) }
        )
    }

    override suspend fun listFiles(
        profile: NetworkServerProfile,
        credential: String,
        remotePath: String,
        showHidden: Boolean
    ): Result<List<RemoteMediaItem>> = withContext(Dispatchers.IO) {
        NetworkPrivacyGate.assertAllowed("Jellyfin listFiles")
        runCatching {
            val baseUrl = buildBaseUrl(profile)
            var session = getOrRefreshSession(profile, credential)
            var token = session.first
            var userId = session.second
            var authHeader = "MediaBrowser Client=\"FreedomPlayer\", Device=\"Android\", DeviceId=\"freedom-${profile.id}\", Version=\"1.0.0\", Token=\"$token\""

            val results = mutableListOf<RemoteMediaItem>()

            if (remotePath.isBlank() || remotePath == "/") {
                // Root view: Retrieve the user's top-level media libraries (Movies, TV Shows, Anime, etc.)
                val viewsUrl = "$baseUrl/Users/$userId/Views"
                var req = Request.Builder()
                    .url(viewsUrl)
                    .header("Authorization", authHeader)
                    .get()
                    .build()

                var resp = client.newCall(req).execute()
                var code = resp.code
                var body = resp.body?.string().orEmpty()
                resp.close()

                // Auto-reconnect if token expired
                if (code == 401) {
                    authSessions.remove(profile.id)
                    session = authenticate(profile, credential).getOrThrow()
                    token = session.first
                    userId = session.second
                    authHeader = "MediaBrowser Client=\"FreedomPlayer\", Device=\"Android\", DeviceId=\"freedom-${profile.id}\", Version=\"1.0.0\", Token=\"$token\""
                    req = Request.Builder()
                        .url("$baseUrl/Users/$userId/Views")
                        .header("Authorization", authHeader)
                        .get()
                        .build()
                    resp = client.newCall(req).execute()
                    code = resp.code
                    body = resp.body?.string().orEmpty()
                    resp.close()
                }

                if (code !in 200..299) throw IllegalStateException("Failed to retrieve Jellyfin libraries (HTTP $code)")

                val json = JSONObject(body)
                val items = json.optJSONArray("Items")
                if (items != null) {
                    for (i in 0 until items.length()) {
                        val item = items.getJSONObject(i)
                        val id = item.getString("Id")
                        val name = item.getString("Name")
                        val thumbUri = "$baseUrl/Items/$id/Images/Primary?maxWidth=400&api_key=$token"

                        val itemPath = if (remotePath.isNotBlank() && remotePath != "/") "$remotePath/$id" else id
                        results.add(
                            RemoteMediaItem(
                                id = "${profile.id}:$id",
                                serverId = profile.id,
                                serverType = ServerType.JELLYFIN,
                                name = name,
                                path = itemPath,
                                sizeBytes = 0L,
                                isDirectory = true,
                                mimeType = null,
                                thumbnailUri = thumbUri,
                                containerExtension = "LIBRARY"
                            )
                        )
                    }
                }
            } else {
                // Inside a library or folder: extract the leaf Jellyfin item ID from breadcrumb paths
                val parentId = remotePath.trimEnd('/').substringAfterLast('/')
                val itemsUrl = "$baseUrl/Users/$userId/Items?ParentId=$parentId&Fields=MediaSources,Overview,RunTimeTicks,ProductionYear,CommunityRating,ChildCount,DateCreated&SortBy=SortName"
                var req = Request.Builder()
                    .url(itemsUrl)
                    .header("Authorization", authHeader)
                    .get()
                    .build()

                var resp = client.newCall(req).execute()
                var code = resp.code
                var body = resp.body?.string().orEmpty()
                resp.close()

                if (code == 401) {
                    authSessions.remove(profile.id)
                    session = authenticate(profile, credential).getOrThrow()
                    token = session.first
                    userId = session.second
                    authHeader = "MediaBrowser Client=\"FreedomPlayer\", Device=\"Android\", DeviceId=\"freedom-${profile.id}\", Version=\"1.0.0\", Token=\"$token\""
                    val retryUrl = "$baseUrl/Users/$userId/Items?ParentId=$parentId&Fields=MediaSources,Overview,RunTimeTicks,ProductionYear,CommunityRating,ChildCount,DateCreated&SortBy=SortName"
                    req = Request.Builder()
                        .url(retryUrl)
                        .header("Authorization", authHeader)
                        .get()
                        .build()
                    resp = client.newCall(req).execute()
                    code = resp.code
                    body = resp.body?.string().orEmpty()
                    resp.close()
                }

                if (code !in 200..299) throw IllegalStateException("Failed to query Jellyfin folder (HTTP $code)")

                val json = JSONObject(body)
                val items = json.optJSONArray("Items")
                if (items != null) {
                    for (i in 0 until items.length()) {
                        val item = items.getJSONObject(i)
                        val id = item.getString("Id")
                        val name = item.getString("Name")
                        val isFolder = item.optBoolean("IsFolder", false)
                        val runTimeTicks = item.optLong("RunTimeTicks", 0L)
                        val durationMs = if (runTimeTicks > 0L) runTimeTicks / 10_000L else 0L

                        val overview = item.optString("Overview").takeIf { it.isNotBlank() }
                        val year = item.optInt("ProductionYear", 0).takeIf { it > 0 }
                        val rating = item.optDouble("CommunityRating", 0.0).toFloat().takeIf { it > 0f }
                        val childCount = item.optInt("ChildCount", 0)
                        val dateCreatedMs = parseIsoDate(item.optString("DateCreated", ""))

                        // Media source container, size & external subtitle streams
                        var sizeBytes = 0L
                        var containerExt = if (isFolder) "FOLDER" else "VIDEO"
                        val externalSubs = mutableListOf<String>()
                        val mediaSources = item.optJSONArray("MediaSources")
                        if (mediaSources != null && mediaSources.length() > 0) {
                            val source = mediaSources.getJSONObject(0)
                            sizeBytes = source.optLong("Size", 0L)
                            val container = source.optString("Container", "")
                            if (container.isNotBlank()) {
                                containerExt = container.uppercase()
                            }
                            val mediaSourceId = source.optString("Id", id)
                            val streams = source.optJSONArray("MediaStreams")
                            if (streams != null) {
                                for (sIdx in 0 until streams.length()) {
                                    val st = streams.getJSONObject(sIdx)
                                    if (st.optString("Type").equals("Subtitle", ignoreCase = true) &&
                                        (st.optBoolean("IsExternal", false) || st.optString("DeliveryMethod").equals("External", ignoreCase = true))
                                    ) {
                                        val subIndex = st.optInt("Index", -1)
                                        if (subIndex >= 0) {
                                            val rawCodec = st.optString("Codec", "srt").lowercase()
                                            val ext = when (rawCodec) {
                                                "subrip", "srt" -> "srt"
                                                "ass", "ssa" -> rawCodec
                                                "vtt", "webvtt" -> "vtt"
                                                else -> "srt"
                                            }
                                            externalSubs.add("$baseUrl/Videos/$id/$mediaSourceId/Subtitles/$subIndex/0/Stream.$ext?api_key=$token")
                                        }
                                    }
                                }
                            }
                        }

                        val streamUri = if (!isFolder) "$baseUrl/Videos/$id/stream?static=true&api_key=$token" else ""
                        val thumbUri = "$baseUrl/Items/$id/Images/Primary?maxWidth=400&api_key=$token"

                        val itemPath = if (remotePath.isNotBlank() && remotePath != "/") "$remotePath/$id" else id
                        results.add(
                            RemoteMediaItem(
                                id = "${profile.id}:$id",
                                serverId = profile.id,
                                serverType = ServerType.JELLYFIN,
                                name = name,
                                path = itemPath,
                                sizeBytes = sizeBytes,
                                dateModifiedMs = dateCreatedMs,
                                durationMs = durationMs,
                                isDirectory = isFolder,
                                mimeType = if (isFolder) null else "video/*",
                                streamUri = streamUri,
                                thumbnailUri = thumbUri,
                                overview = overview,
                                year = year,
                                rating = rating,
                                containerExtension = containerExt,
                                childCount = childCount,
                                externalSubtitleUrls = externalSubs
                            )
                        )
                    }
                }
            }

            results.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
        }.fold(
            onSuccess = { Result.success(it) },
            onFailure = { Result.failure(Exception(NetworkErrorSanitizer.sanitize(it))) }
        )
    }

    override suspend fun resolveStreamUri(
        profile: NetworkServerProfile,
        credential: String,
        item: RemoteMediaItem
    ): Result<String> = withContext(Dispatchers.IO) {
        NetworkPrivacyGate.assertAllowed("Jellyfin resolveStreamUri")
        runCatching {
            if (item.streamUri.isNotBlank()) {
                item.streamUri
            } else {
                val baseUrl = buildBaseUrl(profile)
                val session = getOrRefreshSession(profile, credential)
                val rawId = item.path.substringAfterLast('/')
                "$baseUrl/Videos/$rawId/stream?static=true&api_key=${session.first}"
            }
        }.fold(
            onSuccess = { Result.success(it) },
            onFailure = { Result.failure(Exception(NetworkErrorSanitizer.sanitize(it))) }
        )
    }

    override suspend fun deleteItem(
        profile: NetworkServerProfile,
        credential: String,
        item: RemoteMediaItem
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        NetworkPrivacyGate.assertAllowed("Jellyfin deleteItem")
        runCatching {
            val baseUrl = buildBaseUrl(profile)
            val session = getOrRefreshSession(profile, credential)
            val url = "$baseUrl/Items/${item.path}"
            val req = Request.Builder()
                .url(url)
                .header("X-Emby-Token", session.first)
                .delete()
                .build()
            val resp = client.newCall(req).execute()
            val code = resp.code
            resp.close()
            if (code in 200..299 || code == 204) {
                true
            } else {
                throw IllegalStateException("Jellyfin returned HTTP $code on delete")
            }
        }.fold(
            onSuccess = { Result.success(it) },
            onFailure = { Result.failure(Exception(NetworkErrorSanitizer.sanitize(it))) }
        )
    }

    private suspend fun getOrRefreshSession(profile: NetworkServerProfile, credential: String): Pair<String, String> {
        authSessions[profile.id]?.let { return it }
        // If credential is already a 32-character hex AccessToken
        if (credential.length == 32 && credential.all { it.isLetterOrDigit() } && profile.username.isBlank()) {
            return Pair(credential, "")
        }
        val res = authenticate(profile, credential)
        return res.getOrThrow()
    }

    private fun buildBaseUrl(profile: NetworkServerProfile): String {
        val protocol = if (profile.useSsl) "https" else "http"
        val portPart = if (profile.port > 0) ":${profile.port}" else ""
        val cleanH = profile.host.trim()
            .removePrefix("http://")
            .removePrefix("https://")
            .removePrefix("\\\\")
            .trim('/')
            .trim('\\')
        return "$protocol://$cleanH$portPart"
    }

    private fun parseIsoDate(raw: String): Long {
        val text = raw.trim()
        if (text.isEmpty()) return 0L
        val normalized = text.replace(Regex("\\.\\d+"), "").removeSuffix("Z") + "+0000"
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", java.util.Locale.US)
        return runCatching { fmt.parse(normalized)?.time ?: 0L }.getOrDefault(0L)
    }
}
