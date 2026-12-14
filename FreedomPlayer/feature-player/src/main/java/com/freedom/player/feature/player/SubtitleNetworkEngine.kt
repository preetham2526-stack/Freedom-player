package com.freedom.player.feature.player


import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import com.freedom.player.core.network.NetworkPrivacyGate
import `is`.xyz.mpv.MPVLib
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.zip.GZIPInputStream

internal sealed class SubtitleSearchOutcome {
    data class Success(val items: List<OnlineSubtitle>) : SubtitleSearchOutcome()
    data class Error(val message: String) : SubtitleSearchOutcome()
}

internal fun isValidSubtitlePayload(bytes: ByteArray): Boolean {
    if (bytes.isEmpty()) return false
    val head = bytes.copyOfRange(0, minOf(bytes.size, 512))
        .toString(Charsets.UTF_8)
        .trimStart()
        .lowercase()
    if (head.isBlank()) return false
    if (head.startsWith("<!doctype html") || head.startsWith("<html") || head.startsWith("<head") || head.contains("<title>403") || head.contains("cloudflare")) {
        return false
    }
    return true
}

internal fun subtitleMimeTypeForExtension(ext: String): String = when (ext.lowercase()) {
    "srt" -> "application/x-subrip"
    "vtt" -> "text/vtt"
    "ass", "ssa" -> "text/x-ssa"
    else -> "text/plain"
}


/**
 * Strips common video extensions, bracketed tags, and scene release keywords for clean search matching.
 */
internal fun sanitizeVideoTitle(title: String): String {
    val withoutExt = title.substringBeforeLast('.')
    val cleaned = withoutExt
        .replace(Regex("\\[[^\\]]*\\]"), " ")
        .replace(
            Regex("(?i)\\b(1080p|720p|480p|360p|2160p|4k|uhd|hdr|hdr10|dv|bluray|blu-ray|bdrip|brrip|web-dl|webdl|webrip|web-rip|hdtv|dvdrip|dvd|remux|proper|repack|x264|x265|h264|h265|hevc|avc|xvid|aac|ac3|dts|dts-hd|truehd|atmos|flac|eac3|ddp5\\.1|dd5\\.1|5\\.1|7\\.1|rarbg|yts|yify|galaxyrg|ezrv|fgt|psa|qxr|sparks|evo)\\b"),
            " "
        )
        .replace(Regex("[._\\-]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
    return cleaned.ifBlank { withoutExt.replace('.', ' ').trim() }
}


/**
 * Searches OpenSubtitles REST API with rapid timeout, clean JSON handling, and explicit error reporting.
 */
internal suspend fun searchOnlineSubtitlesWithStatus(query: String, preferredLang: String = "eng"): SubtitleSearchOutcome = withContext(Dispatchers.IO) {
    if (!NetworkPrivacyGate.isAllowed()) {
        return@withContext SubtitleSearchOutcome.Error("Privacy Mode is active: external network search is blocked.")
    }
    try {
        val clean = query.lowercase().trim()
        val normalized = clean.replace(Regex("[^a-z0-9\\s]"), " ").replace(Regex("\\s+"), " ").trim()
        if (normalized.isBlank()) return@withContext SubtitleSearchOutcome.Success(emptyList())

        var outcome = executeOpenSubtitlesQueryWithStatus(normalized, preferredLang)
        if (outcome is SubtitleSearchOutcome.Success && outcome.items.isEmpty() && normalized.contains(Regex("\\b(19|20)\\d{2}\\b"))) {
            val withoutYear = normalized.replace(Regex("\\b(19|20)\\d{2}\\b"), "").replace(Regex("\\s+"), " ").trim()
            if (withoutYear.isNotBlank() && withoutYear != normalized) {
                outcome = executeOpenSubtitlesQueryWithStatus(withoutYear, preferredLang)
            }
        }
        outcome
    } catch (e: Exception) {
        SubtitleSearchOutcome.Error("Search failed: ${e.localizedMessage ?: e.javaClass.simpleName}")
    }
}

internal suspend fun searchOnlineSubtitles(query: String, preferredLang: String = "eng"): List<OnlineSubtitle> =
    (searchOnlineSubtitlesWithStatus(query, preferredLang) as? SubtitleSearchOutcome.Success)?.items ?: emptyList()


/**
 * Direct in-app YouTube caption search and retrieval using the YouTube InnerTube API.
 */
internal suspend fun searchYouTubeCaptionsWithStatus(
    query: String,
    preferredLang: String = "eng"
): SubtitleSearchOutcome = withContext(Dispatchers.IO) {
    if (!NetworkPrivacyGate.isAllowed()) {
        return@withContext SubtitleSearchOutcome.Error("Privacy Mode is active: external network search is blocked.")
    }
    try {
        val sanitized = sanitizeVideoTitle(query)
        if (sanitized.isBlank()) return@withContext SubtitleSearchOutcome.Success(emptyList())

        val searchUrl = URL("https://www.youtube.com/youtubei/v1/search?prettyPrint=false")
        val searchPayload = JSONObject().apply {
            put("query", "$sanitized subtitles")
            put("context", JSONObject().apply {
                put("client", JSONObject().apply {
                    put("clientName", "ANDROID")
                    put("clientVersion", "19.09.37")
                    put("hl", "en")
                    put("gl", "US")
                })
            })
        }

        val searchConn = com.freedom.player.core.network.NetworkPrivacyHttp.openHttpConnection(searchUrl).apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("User-Agent", "com.google.android.youtube/19.09.37 (Linux; U; Android 13) gzip")
            connectTimeout = 8000
            readTimeout = 8000
            doOutput = true
        }

        val responseCode = try {
            searchConn.outputStream.use { os ->
                os.write(searchPayload.toString().toByteArray(Charsets.UTF_8))
            }
            searchConn.responseCode
        } catch (e: Exception) {
            searchConn.disconnect()
            return@withContext SubtitleSearchOutcome.Error("YouTube search failed: ${e.localizedMessage ?: e.javaClass.simpleName}")
        }
        if (responseCode !in 200..299) {
            searchConn.disconnect()
            return@withContext SubtitleSearchOutcome.Error("YouTube returned HTTP $responseCode.")
        }

        val jsonText = try {
            searchConn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            searchConn.disconnect()
        }
        val root = JSONObject(jsonText)

        // Parse candidate videoIds from InnerTube search response
        val videoCandidates = mutableListOf<Pair<String, String>>()
        val sectionList = root.optJSONObject("contents")
            ?.optJSONObject("sectionListRenderer")
            ?.optJSONArray("contents")

        if (sectionList != null) {
            for (i in 0 until sectionList.length()) {
                val itemSection = sectionList.optJSONObject(i)?.optJSONObject("itemSectionRenderer") ?: continue
                val items = itemSection.optJSONArray("contents") ?: continue
                for (j in 0 until items.length()) {
                    val vr = items.optJSONObject(j)?.optJSONObject("videoRenderer") ?: continue
                    val vid = vr.optString("videoId")
                    val titleRuns = vr.optJSONObject("title")?.optJSONArray("runs")
                    val title = titleRuns?.optJSONObject(0)?.optString("text") ?: "YouTube Video"
                    if (vid.isNotBlank()) {
                        videoCandidates.add(vid to title)
                        if (videoCandidates.size >= 3) break
                    }
                }
                if (videoCandidates.size >= 3) break
            }
        }

        if (videoCandidates.isEmpty()) return@withContext SubtitleSearchOutcome.Success(emptyList())

        val results = mutableListOf<OnlineSubtitle>()
        for ((vid, vidTitle) in videoCandidates) {
            val playerUrl = URL("https://www.youtube.com/youtubei/v1/player?prettyPrint=false")
            val playerPayload = JSONObject().apply {
                put("videoId", vid)
                put("context", JSONObject().apply {
                    put("client", JSONObject().apply {
                        put("clientName", "ANDROID")
                        put("clientVersion", "19.09.37")
                        put("hl", "en")
                        put("gl", "US")
                    })
                })
            }

            val playerConn = com.freedom.player.core.network.NetworkPrivacyHttp.openHttpConnection(playerUrl).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("User-Agent", "com.google.android.youtube/19.09.37 (Linux; U; Android 13) gzip")
                connectTimeout = 6000
                readTimeout = 6000
                doOutput = true
            }

            try {
                playerConn.outputStream.use { os ->
                    os.write(playerPayload.toString().toByteArray(Charsets.UTF_8))
                }

                if (playerConn.responseCode in 200..299) {
                    val playerJson = playerConn.inputStream.bufferedReader().use { it.readText() }
                    val pRoot = JSONObject(playerJson)
                    val captionTracks = pRoot.optJSONObject("captions")
                        ?.optJSONObject("playerCaptionsTracklistRenderer")
                        ?.optJSONArray("captionTracks")

                    if (captionTracks != null) {
                        for (c in 0 until captionTracks.length()) {
                            val track = captionTracks.optJSONObject(c) ?: continue
                            val rawBaseUrl = track.optString("baseUrl")
                            if (rawBaseUrl.isBlank()) continue
                            val dlUrl = if (rawBaseUrl.contains("fmt=")) rawBaseUrl else "$rawBaseUrl&fmt=vtt"
                            val langCode = track.optString("languageCode", "en")
                            val trackName = track.optJSONObject("name")?.optJSONArray("runs")?.optJSONObject(0)?.optString("text")
                                ?: langCode.uppercase()

                            results.add(
                                OnlineSubtitle(
                                    fileName = "$vidTitle [$trackName]",
                                    language = langCode.uppercase(),
                                    downloadUrl = dlUrl,
                                    format = "vtt",
                                    downloads = 500
                                )
                            )
                        }
                    }
                }
            } finally {
                playerConn.disconnect()
            }
        }
        val sorted = results.sortedWith(
            compareByDescending<OnlineSubtitle> {
                it.language.contains(preferredLang, ignoreCase = true) ||
                it.language.equals("EN", ignoreCase = true) ||
                it.language.equals("ENG", ignoreCase = true)
            }.thenBy { it.language }
        )
        SubtitleSearchOutcome.Success(sorted)
    } catch (e: Exception) {
        SubtitleSearchOutcome.Error("YouTube search failed: ${e.localizedMessage ?: e.javaClass.simpleName}")
    }
}

internal suspend fun searchYouTubeCaptions(
    query: String,
    preferredLang: String = "eng"
): List<OnlineSubtitle> =
    (searchYouTubeCaptionsWithStatus(query, preferredLang) as? SubtitleSearchOutcome.Success)?.items ?: emptyList()


internal fun executeOpenSubtitlesQueryWithStatus(q: String, preferredLang: String = "eng"): SubtitleSearchOutcome {
    if (!NetworkPrivacyGate.isAllowed()) {
        return SubtitleSearchOutcome.Error("Privacy Mode is active: external network search is blocked.")
    }
    return try {
        val encoded = URLEncoder.encode(q, "UTF-8")
        val langCode = when (preferredLang.lowercase()) {
            "en", "eng", "english" -> "eng"
            "all", "" -> ""
            else -> preferredLang.trim().lowercase().take(3)
        }
        val langPath = if (langCode.isNotBlank()) "/sublanguageid-$langCode" else ""

        // 1. Query with preferred language filter first
        val targeted = queryOpenSubtitlesEndpointWithStatus("https://rest.opensubtitles.org/search${langPath}/query-$encoded")
        if (targeted is SubtitleSearchOutcome.Error) return targeted
        val targetedItems = (targeted as SubtitleSearchOutcome.Success).items
        if (targetedItems.isNotEmpty()) {
            return SubtitleSearchOutcome.Success(targetedItems.sortedByDescending { it.downloads })
        }

        // 2. Fall back to unrestricted search if targeted search was empty
        if (langPath.isNotBlank()) {
            val fallback = queryOpenSubtitlesEndpointWithStatus("https://rest.opensubtitles.org/search/query-$encoded")
            if (fallback is SubtitleSearchOutcome.Error) return fallback
            val fallbackItems = (fallback as SubtitleSearchOutcome.Success).items
            return SubtitleSearchOutcome.Success(
                fallbackItems.sortedWith(
                    compareByDescending<OnlineSubtitle> {
                        it.language.contains(preferredLang, ignoreCase = true) || it.language.equals("English", ignoreCase = true)
                    }.thenByDescending { it.downloads }
                )
            )
        }
        SubtitleSearchOutcome.Success(emptyList())
    } catch (e: Exception) {
        SubtitleSearchOutcome.Error("OpenSubtitles error: ${e.localizedMessage ?: e.javaClass.simpleName}")
    }
}

internal fun executeOpenSubtitlesQuery(q: String, preferredLang: String = "eng"): List<OnlineSubtitle> =
    (executeOpenSubtitlesQueryWithStatus(q, preferredLang) as? SubtitleSearchOutcome.Success)?.items ?: emptyList()


internal fun queryOpenSubtitlesEndpointWithStatus(urlString: String): SubtitleSearchOutcome {
    if (!NetworkPrivacyGate.isAllowed()) {
        return SubtitleSearchOutcome.Error("Privacy Mode is active: external network search is blocked.")
    }
    val conn = com.freedom.player.core.network.NetworkPrivacyHttp.openHttpConnection(URL(urlString)).apply {
        setRequestProperty("User-Agent", "TemporaryUserAgent")
        connectTimeout = 8000
        readTimeout = 8000
        instanceFollowRedirects = true
    }
    return try {
        val responseCode = conn.responseCode
        when (responseCode) {
            429 -> return SubtitleSearchOutcome.Error("OpenSubtitles rate limit reached (HTTP 429). Try again shortly or use a web provider.")
            401, 403 -> return SubtitleSearchOutcome.Error("OpenSubtitles denied access (HTTP $responseCode). Try a web provider below.")
            !in 200..299 -> return SubtitleSearchOutcome.Error("OpenSubtitles returned HTTP $responseCode.")
        }

        val text = conn.inputStream.bufferedReader().use { it.readText() }
        if (text.isBlank() || !text.trim().startsWith("[")) {
            return SubtitleSearchOutcome.Success(emptyList())
        }

        val array = JSONArray(text)
        val list = mutableListOf<OnlineSubtitle>()
        for (i in 0 until minOf(array.length(), 25)) {
            val obj = array.optJSONObject(i) ?: continue
            val fileName = obj.optString("SubFileName", "").ifBlank {
                obj.optString("MovieReleaseName", "Subtitle $i")
            }
            val lang = obj.optString("LanguageName", "Unknown")
            val dl = obj.optString("SubDownloadLink", "")
            val fmt = obj.optString("SubFormat", "srt")
            val count = obj.optInt("SubDownloadsCnt", 0)
            if (dl.isNotBlank()) {
                list.add(OnlineSubtitle(fileName, lang, dl, fmt, count))
            }
        }
        SubtitleSearchOutcome.Success(list)
    } catch (e: Exception) {
        SubtitleSearchOutcome.Error("Network error: ${e.localizedMessage ?: e.javaClass.simpleName}")
    } finally {
        conn.disconnect()
    }
}

internal fun queryOpenSubtitlesEndpoint(urlString: String): List<OnlineSubtitle> =
    (queryOpenSubtitlesEndpointWithStatus(urlString) as? SubtitleSearchOutcome.Success)?.items ?: emptyList()


/**
 * Downloads the subtitle (.gz or raw text), extracts, and loads into MPV.
 */
internal suspend fun downloadAndApplySubtitle(
    context: Context,
    item: OnlineSubtitle,
    state: PlayerState
): Boolean = withContext(Dispatchers.IO) {
    if (!com.freedom.player.core.network.NetworkPrivacyGate.isAllowed()) return@withContext false
    runCatching {
        val subDir = File(context.cacheDir, "subtitles").also { it.mkdirs() }
        subDir.listFiles()?.let { files ->
            if (files.size > 20) {
                files.sortedBy { it.lastModified() }
                    .take(files.size - 20)
                    .forEach { it.delete() }
            }
        }
        val ext = item.format.lowercase().trim().ifBlank { "srt" }.let { if (it.startsWith(".")) it.drop(1) else it }
        val rawBase = item.fileName.filter { it.isLetterOrDigit() || it in "._-" }.take(40)
        val cleanName = if (rawBase.lowercase().endsWith(".$ext")) {
            rawBase.substringBeforeLast(".$ext")
        } else {
            rawBase.substringBeforeLast(".")
        }.ifBlank { "subtitle" }
        val destFile = File(subDir, "sub_${System.currentTimeMillis()}_${cleanName}.$ext")
        val conn = com.freedom.player.core.network.NetworkPrivacyHttp.openHttpConnection(URL(item.downloadUrl)).apply {
            setRequestProperty("User-Agent", "TemporaryUserAgent")
            connectTimeout = 10000
            readTimeout = 10000
            instanceFollowRedirects = true
        }
        try {
            if (conn.responseCode !in 200..299) return@withContext false
            val bytes = conn.inputStream.use { rawIn ->
                val bis = BufferedInputStream(rawIn)
                bis.mark(4)
                val b1 = bis.read()
                val b2 = bis.read()
                bis.reset()
                val stream: InputStream = if (b1 == 0x1f && b2 == 0x8b) {
                    GZIPInputStream(bis)
                } else {
                    bis
                }
                stream.readBytes()
            }
            if (!isValidSubtitlePayload(bytes)) return@withContext false
            destFile.outputStream().use { out -> out.write(bytes) }
            withContext(Dispatchers.Main) {
                MPVLib.command(arrayOf("sub-add", destFile.absolutePath, "select"))
                state.subtitlesEnabled = true
                state.lastLoadedSubtitlePath = destFile.absolutePath
                state.trackListVersion++
            }
            true
        } finally {
            conn.disconnect()
        }
    }.getOrElse { false }
}


/**
 * Downloads subtitle file and saves to Downloads/FreedomSubtitles without forcing immediate load.
 * On Android 10+ (API 29+), uses MediaStore.Downloads API to eliminate scoped storage permission failures.
 */
@Suppress("UNUSED_PARAMETER")
internal suspend fun downloadSubtitleOnly(
    context: Context,
    item: OnlineSubtitle,
    state: PlayerState
): Boolean = withContext(Dispatchers.IO) {
    if (!com.freedom.player.core.network.NetworkPrivacyGate.isAllowed()) return@withContext false
    runCatching {
        val ext = item.format.lowercase().trim().ifBlank { "srt" }.let { if (it.startsWith(".")) it.drop(1) else it }
        val rawBase = item.fileName.filter { it.isLetterOrDigit() || it in "._-" }.take(40)
        val cleanName = if (rawBase.lowercase().endsWith(".$ext")) {
            rawBase.substringBeforeLast(".$ext")
        } else {
            rawBase.substringBeforeLast(".")
        }.ifBlank { "subtitle" }
        val fileName = "${cleanName}.$ext"
        val conn = com.freedom.player.core.network.NetworkPrivacyHttp.openHttpConnection(URL(item.downloadUrl)).apply {
            setRequestProperty("User-Agent", "TemporaryUserAgent")
            connectTimeout = 10000
            readTimeout = 10000
            instanceFollowRedirects = true
        }
        val bytes = try {
            if (conn.responseCode !in 200..299) return@withContext false
            conn.inputStream.use { rawIn ->
                val bis = BufferedInputStream(rawIn)
                bis.mark(4)
                val b1 = bis.read()
                val b2 = bis.read()
                bis.reset()
                val stream: InputStream = if (b1 == 0x1f && b2 == 0x8b) {
                    GZIPInputStream(bis)
                } else {
                    bis
                }
                stream.readBytes()
            }
        } finally {
            conn.disconnect()
        }
        if (!isValidSubtitlePayload(bytes)) return@withContext false

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, subtitleMimeTypeForExtension(ext))
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/FreedomSubtitles")
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
            if (uri != null) {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(bytes)
                }
                true
            } else {
                false
            }
        } else {
            val targetDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "FreedomSubtitles").also { it.mkdirs() }
            val destFile = File(targetDir, fileName)
            destFile.outputStream().use { out -> out.write(bytes) }
            true
        }
    }.getOrElse { false }
}


internal fun openWebSubtitleSearch(
    context: Context,
    query: String,
    provider: WebSubtitleProvider,
    preferredLang: String = "eng"
) {
    if (!com.freedom.player.core.network.NetworkPrivacyGate.isAllowed()) {
        android.widget.Toast.makeText(context, "Privacy Mode active: External web search blocked.", android.widget.Toast.LENGTH_SHORT).show()
        return
    }
    runCatching {
        val sanitized = sanitizeVideoTitle(query)
        val encoded = URLEncoder.encode(sanitized.trim(), "UTF-8")
        val langCode = when (preferredLang.lowercase()) {
            "en", "eng", "english" -> "eng"
            "all", "" -> "all"
            else -> preferredLang.trim().lowercase().take(3)
        }
        val url = when (provider) {
            WebSubtitleProvider.OPENSUBTITLES_ORG ->
                "https://www.opensubtitles.org/en/search2/sublanguageid-$langCode/moviename-$encoded"
            WebSubtitleProvider.OPENSUBTITLES_COM ->
                "https://www.opensubtitles.com/en/$langCode/search-all/q-$encoded"
            WebSubtitleProvider.SUBDL ->
                "https://subdl.com/search/$encoded"
            WebSubtitleProvider.YOUTUBE_SUBS ->
                "https://www.youtube.com/results?search_query=$encoded+$langCode+subtitles"
            WebSubtitleProvider.YTS_SUBS ->
                "https://yts-subs.com/search/$encoded"
            WebSubtitleProvider.GOOGLE_SRT ->
                "https://www.google.com/search?q=$encoded+subtitles+$langCode+srt"
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

