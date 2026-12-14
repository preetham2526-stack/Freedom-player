package com.freedom.player.feature.networkstorage.client

import android.net.Uri
import android.util.Xml
import com.freedom.player.core.network.NetworkPrivacyGate
import com.freedom.player.feature.networkstorage.model.NetworkServerProfile
import com.freedom.player.feature.networkstorage.model.RemoteMediaItem
import com.freedom.player.feature.networkstorage.model.ServerType
import com.freedom.player.feature.networkstorage.stream.WebDavLoopbackStreamServer
import com.freedom.player.feature.networkstorage.util.NetworkErrorSanitizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class WebDavStorageClient(
    private val loopbackStreamServer: WebDavLoopbackStreamServer? = null
) : INetworkStorageClient {

    private val client = com.freedom.player.core.network.NetworkPrivacyHttp.newClientBuilder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val supportedVideoExtensions = setOf(
        "mp4", "mkv", "avi", "mov", "webm", "flv", "ts", "m4v", "wmv", "3gp", "vob", "ogv",
        "m2ts", "mts", "iso", "rmvb", "asf", "divx", "f4v", "mpg", "mpeg", "tp", "trp", "m2t", "264", "265", "hevc"
    )

    private val supportedSubtitleExtensions = setOf("srt", "ass", "ssa", "vtt", "sub")

    private val propfindBody = """
        <?xml version="1.0" encoding="utf-8" ?>
        <D:propfind xmlns:D="DAV:">
            <D:prop>
                <D:displayname/>
                <D:getlastmodified/>
                <D:getcontentlength/>
                <D:resourcetype/>
            </D:prop>
        </D:propfind>
    """.trimIndent().toRequestBody("application/xml; charset=utf-8".toMediaType())

    override suspend fun testConnection(profile: NetworkServerProfile, credential: String): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            NetworkPrivacyGate.assertAllowed("WebDAV testConnection")
            val url = buildUrl(profile, profile.pathOrShare)
            val reqBuilder = Request.Builder()
                .url(url)
                .header("Depth", "0")
                .method("PROPFIND", propfindBody)

            applyAuth(reqBuilder, profile, credential)

            val call = client.newCall(reqBuilder.build())
            val response = call.execute()
            val code = response.code
            response.close()

            if (code in 200..299 || code == 207) {
                true
            } else if (code == 401) {
                throw IllegalStateException("Authentication failed: Invalid WebDAV username or password")
            } else if (code == 404) {
                throw IllegalStateException("WebDAV path '${profile.pathOrShare}' was not found on server")
            } else {
                throw IllegalStateException("WebDAV server returned HTTP status code $code")
            }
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
        NetworkPrivacyGate.assertAllowed("WebDAV listFiles")
        runCatching {
            val fullTarget = if (remotePath.isBlank()) profile.pathOrShare else remotePath
            val url = buildUrl(profile, fullTarget)

            val reqBuilder = Request.Builder()
                .url(url)
                .header("Depth", "1")
                .method("PROPFIND", propfindBody)

            applyAuth(reqBuilder, profile, credential)

            val response = client.newCall(reqBuilder.build()).execute()
            val code = response.code
            val bodyString = response.body?.string().orEmpty()
            response.close()

            if (code !in 200..299 && code != 207) {
                if (code == 401) throw IllegalStateException("WebDAV authentication required (HTTP 401)")
                if (code == 404) throw IllegalStateException("Path not found on WebDAV server (HTTP 404)")
                throw IllegalStateException("WebDAV server returned error code $code")
            }

            parseWebDavXml(bodyString, profile, fullTarget, showHidden)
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
        runCatching {
            NetworkPrivacyGate.assertAllowed("WebDAV resolveStreamUri")
            val targetUrl = buildUrl(profile, item.path)
            if (loopbackStreamServer != null && !profile.isAnonymous && profile.username.isNotBlank()) {
                val authHeader = Credentials.basic(profile.username, credential)
                loopbackStreamServer.start()
                loopbackStreamServer.registerStream(profile.id, targetUrl, authHeader, item.name)
            } else {
                targetUrl
            }
        }
    }

    override suspend fun deleteItem(
        profile: NetworkServerProfile,
        credential: String,
        item: RemoteMediaItem
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        NetworkPrivacyGate.assertAllowed("WebDAV deleteItem")
        runCatching {
            val url = buildUrl(profile, item.path)
            val reqBuilder = Request.Builder()
                .url(url)
                .delete()
            applyAuth(reqBuilder, profile, credential)
            val resp = client.newCall(reqBuilder.build()).execute()
            val code = resp.code
            resp.close()
            if (code in 200..299 || code == 204) {
                true
            } else {
                throw IllegalStateException("WebDAV server returned HTTP $code on delete")
            }
        }.fold(
            onSuccess = { Result.success(it) },
            onFailure = { Result.failure(Exception(NetworkErrorSanitizer.sanitize(it))) }
        )
    }

    override suspend fun renameItem(
        profile: NetworkServerProfile,
        credential: String,
        item: RemoteMediaItem,
        newName: String
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        NetworkPrivacyGate.assertAllowed("WebDAV renameItem")
        runCatching {
            val oldUrl = buildUrl(profile, item.path)
            val parentPath = item.path.substringBeforeLast('/', "")
            val newRemotePath = if (parentPath.isBlank()) "/$newName" else "$parentPath/$newName"
            val newUrl = buildUrl(profile, newRemotePath)

            val reqBuilder = Request.Builder()
                .url(oldUrl)
                .header("Destination", newUrl)
                .header("Overwrite", "F")
                .method("MOVE", null)
            applyAuth(reqBuilder, profile, credential)
            val resp = client.newCall(reqBuilder.build()).execute()
            val code = resp.code
            resp.close()
            if (code in 200..299 || code == 201 || code == 204) {
                true
            } else {
                throw IllegalStateException("WebDAV server returned HTTP $code on rename")
            }
        }.fold(
            onSuccess = { Result.success(it) },
            onFailure = { Result.failure(Exception(NetworkErrorSanitizer.sanitize(it))) }
        )
    }

    private fun buildUrl(profile: NetworkServerProfile, path: String): String {
        val protocol = if (profile.useSsl) "https" else "http"
        val portPart = if (profile.port > 0) ":${profile.port}" else ""
        val hostCleaned = cleanHost(profile.host)
        val hostPart = hostCleaned.substringBefore('/')
        val hostBasePath = hostCleaned.substringAfter('/', "")
        val baseSegments = hostBasePath.split("/").filter { it.isNotBlank() }
        val pathSegments = path.trim().split("/").filter { it.isNotBlank() }
        val combined = if (baseSegments.isNotEmpty() && !pathSegments.take(baseSegments.size).equals(baseSegments)) {
            baseSegments + pathSegments
        } else {
            pathSegments
        }
        val encodedPath = combined.joinToString("/") { Uri.encode(it) }
        val cleanPath = "/" + encodedPath
        return "$protocol://$hostPart$portPart$cleanPath"
    }

    private fun cleanHost(rawHost: String): String {
        return rawHost.trim()
            .removePrefix("http://")
            .removePrefix("https://")
            .removePrefix("webdav://")
            .removePrefix("\\\\")
            .trim('/')
            .trim('\\')
    }

    private fun applyAuth(builder: Request.Builder, profile: NetworkServerProfile, credential: String) {
        if (!profile.isAnonymous && profile.username.isNotBlank()) {
            builder.header("Authorization", Credentials.basic(profile.username, credential))
        }
    }

    private fun parseWebDavXml(
        xml: String,
        profile: NetworkServerProfile,
        requestPath: String,
        showHidden: Boolean = false
    ): List<RemoteMediaItem> {
        val parser = Xml.newPullParser()
        parser.setInput(StringReader(xml))

        val results = mutableListOf<RemoteMediaItem>()
        val subtitleFiles = mutableListOf<Pair<String, String>>() // (name, hrefClean)
        var eventType = parser.eventType

        var currentHref = ""
        var currentDisplayName = ""
        var currentLength: Long = 0L
        var currentLastModifiedMs: Long = 0L
        var isCollection = false

        val cleanRequestPath = "/" + requestPath.trim().removePrefix("/").removeSuffix("/")

        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name?.lowercase()?.substringAfterLast(":")) {
                        "response" -> {
                            currentHref = ""
                            currentDisplayName = ""
                            currentLength = 0L
                            currentLastModifiedMs = 0L
                            isCollection = false
                        }
                        "href" -> {
                            currentHref = parser.nextText()
                        }
                        "displayname" -> {
                            currentDisplayName = parser.nextText()
                        }
                        "getcontentlength" -> {
                            currentLength = parser.nextText().toLongOrNull() ?: 0L
                        }
                        "getlastmodified" -> {
                            currentLastModifiedMs = parseRfc1123Date(parser.nextText())
                        }
                        "collection" -> {
                            isCollection = true
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name?.lowercase()?.substringAfterLast(":") == "response") {
                        val rawHref = currentHref.trim()
                        val pathOnly = if (rawHref.startsWith("http://", ignoreCase = true) || rawHref.startsWith("https://", ignoreCase = true)) {
                            runCatching { URI(rawHref).path }.getOrDefault(rawHref)
                        } else {
                            rawHref
                        }
                        val decodedHref = runCatching { URLDecoder.decode(pathOnly, "UTF-8") }.getOrDefault(pathOnly)
                        val hrefClean = "/" + decodedHref.trim().removePrefix("/").removeSuffix("/")

                        // Skip the self-reference (Depth 0 element)
                        if (hrefClean.isNotEmpty() && !hrefClean.equals(cleanRequestPath, ignoreCase = true)) {
                            val name = currentDisplayName.ifBlank { hrefClean.substringAfterLast('/') }
                            val isHidden = name.startsWith(".")
                            if (!isHidden || showHidden) {
                                val ext = name.substringAfterLast('.', "").lowercase()

                                if (!isCollection && supportedSubtitleExtensions.contains(ext)) {
                                    subtitleFiles.add(name to hrefClean)
                                } else if (isCollection || supportedVideoExtensions.contains(ext)) {
                                    results.add(
                                        RemoteMediaItem(
                                            id = "${profile.id}:$hrefClean",
                                            serverId = profile.id,
                                            serverType = ServerType.WEBDAV,
                                            name = name,
                                            path = hrefClean,
                                            sizeBytes = currentLength,
                                            dateModifiedMs = currentLastModifiedMs,
                                            isDirectory = isCollection,
                                            mimeType = if (isCollection) null else "video/*",
                                            containerExtension = ext.uppercase()
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
            eventType = parser.next()
        }

        val finalResults = if (subtitleFiles.isEmpty()) {
            results
        } else {
            results.map { item ->
                if (item.isDirectory) item else {
                    val base = item.name.substringBeforeLast('.')
                    val matched = subtitleFiles.filter { (subName, _) ->
                        val subBase = subName.substringBeforeLast('.')
                        subBase.equals(base, ignoreCase = true) || subBase.startsWith("$base.", ignoreCase = true)
                    }.map { it.second }
                    if (matched.isEmpty()) item else item.copy(externalSubtitleUrls = matched)
                }
            }
        }
        return finalResults.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
    }

    private fun parseRfc1123Date(raw: String): Long {
        val text = raw.trim()
        if (text.isEmpty()) return 0L
        val fmt = java.text.SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", java.util.Locale.US)
        return runCatching { fmt.parse(text)?.time ?: 0L }.getOrDefault(0L)
    }
}
