package com.freedom.player.core.network.youtube

import com.freedom.player.core.network.NetworkPrivacyGate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.stream.StreamType

/**
 * On-device YouTube search and stream extractor backed by NewPipeExtractor.
 * All operations enforce [NetworkPrivacyGate.assertAllowed] before touching the network.
 */
object YouTubeExtractorService {

    @Volatile
    private var initialized = false
    private val initLock = Any()

    fun ensureInitialized() {
        if (initialized) return
        synchronized(initLock) {
            if (!initialized) {
                NewPipe.init(YouTubeDownloaderImpl.instance, Localization.DEFAULT)
                initialized = true
            }
        }
    }

    private val thumbClient: okhttp3.OkHttpClient by lazy {
        okhttp3.OkHttpClient.Builder()
            .connectTimeout(8, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
            .build()
    }

    suspend fun fetchThumbnailBytes(url: String): ByteArray? = withContext(Dispatchers.IO) {
        runCatching {
            NetworkPrivacyGate.assertAllowed("YouTube thumbnail")
            val req = okhttp3.Request.Builder().url(url).build()
            thumbClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) null else resp.body?.bytes()
            }
        }.getOrNull()
    }

    private fun StreamInfoItem.toSearchItem(): YouTubeSearchItem? {
        val itemUrl = url ?: return null
        val videoId = YouTubeUrlParser.extractVideoId(itemUrl) ?: itemUrl
        val thumb = thumbnails.maxByOrNull { it.width * it.height }?.url
        val isLive = streamType == StreamType.LIVE_STREAM ||
            streamType == StreamType.AUDIO_LIVE_STREAM
        return YouTubeSearchItem(
            videoId = videoId,
            url = itemUrl,
            title = name ?: "YouTube Video",
            uploaderName = uploaderName ?: "",
            durationMs = if (duration > 0) duration * 1000L else 0L,
            viewCount = viewCount,
            thumbnailUrl = thumb,
            isLive = isLive
        )
    }

    private fun normalizeCodecLabel(rawCodec: String?, format: MediaFormat?): String {
        val c = rawCodec?.lowercase().orEmpty()
        return when {
            c.startsWith("av01") || c.contains("av1") -> "AV1"
            c.startsWith("vp9") || c.startsWith("vp09") || c.contains("vp9") -> "VP9"
            c.startsWith("avc") || c.contains("h264") -> "H.264"
            c.startsWith("hev") || c.startsWith("hvc") || c.contains("h265") -> "HEVC"
            format == MediaFormat.WEBM -> "VP9"
            format == MediaFormat.MPEG_4 -> "H.264"
            else -> ""
        }
    }

    private fun codecPreferenceRank(codecLabel: String, preferredCodec: String): Int {
        val pref = preferredCodec.lowercase().trim()
        val label = codecLabel.lowercase()
        return when (pref) {
            "av1" -> if (label == "av1") 3 else if (label == "vp9") 2 else 1
            "vp9" -> if (label == "vp9") 3 else if (label == "h.264") 2 else 1
            "h264", "h.264" -> if (label == "h.264") 3 else if (label == "vp9") 2 else 1
            else -> 0
        }
    }

    suspend fun searchVideos(query: String, maxResults: Int = 25): Result<List<YouTubeSearchItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                NetworkPrivacyGate.assertAllowed("YouTube search")
                val trimmed = query.trim()
                if (trimmed.isEmpty()) return@runCatching emptyList()

                ensureInitialized()
                val yt = ServiceList.YouTube
                val searchHandler = yt.getSearchQHFactory().fromQuery(trimmed)
                val info = SearchInfo.getInfo(yt, searchHandler)

                info.relatedItems
                    .filterIsInstance<StreamInfoItem>()
                    .take(maxResults)
                    .mapNotNull { it.toSearchItem() }
            }
        }

    suspend fun resolveVideo(
        urlOrId: String,
        preferredMaxHeight: Int = 1080,
        preferredCodec: String = "auto"
    ): Result<YouTubeResolvedVideo> = withContext(Dispatchers.IO) {
        runCatching {
            NetworkPrivacyGate.assertAllowed("YouTube stream extraction")
            ensureInitialized()

            val canonicalUrl = YouTubeUrlParser.canonicalWatchUrl(urlOrId)
            val info = StreamInfo.getInfo(ServiceList.YouTube, canonicalUrl)

            val isLive = info.streamType == StreamType.LIVE_STREAM ||
                info.streamType == StreamType.AUDIO_LIVE_STREAM

            val bestAudio = info.audioStreams
                .filter { !it.content.isNullOrBlank() }
                .sortedWith(
                    compareByDescending<org.schabi.newpipe.extractor.stream.AudioStream> {
                        it.format == MediaFormat.M4A || it.format == MediaFormat.WEBMA_OPUS
                    }.thenByDescending { it.averageBitrate }
                )
                .firstOrNull()
            val bestM4aAudio = info.audioStreams
                .filter { !it.content.isNullOrBlank() && it.format == MediaFormat.M4A }
                .maxByOrNull { it.averageBitrate }
            val bestAudioUrl = bestAudio?.content
            val downloadAudioUrl = bestM4aAudio?.content ?: bestAudioUrl

            val qualityMap = linkedMapOf<String, YouTubeQualityOption>()
            val mp4VideoUrlByLabel = mutableMapOf<String, String>()
            info.videoOnlyStreams
                .filter { !it.content.isNullOrBlank() && it.format == MediaFormat.MPEG_4 }
                .sortedByDescending { it.bitrate }
                .forEach { vs ->
                    val h = vs.height
                    if (h > 0) {
                        val fps = if (vs.fps > 30) vs.fps else 30
                        val label = if (fps > 30) "${h}p${fps}" else "${h}p"
                        mp4VideoUrlByLabel.putIfAbsent(label, vs.content)
                    }
                }

            // 1. High-resolution DASH video-only streams paired with best audio
            if (!bestAudioUrl.isNullOrBlank()) {
                info.videoOnlyStreams
                    .filter { !it.content.isNullOrBlank() }
                    .sortedWith(
                        compareByDescending<org.schabi.newpipe.extractor.stream.VideoStream> { it.height }
                            .thenByDescending { it.fps }
                            .thenByDescending { codecPreferenceRank(normalizeCodecLabel(it.codec, it.format), preferredCodec) }
                            .thenByDescending { it.format == MediaFormat.MPEG_4 || it.format == MediaFormat.WEBM }
                            .thenByDescending { it.bitrate }
                    )
                    .forEach { vs ->
                        val h = vs.height
                        if (h <= 0) return@forEach
                        val fps = if (vs.fps > 30) vs.fps else 30
                        val label = if (fps > 30) "${h}p${fps}" else "${h}p"
                        if (!qualityMap.containsKey(label)) {
                            qualityMap[label] = YouTubeQualityOption(
                                id = "${h}p_${fps}_dash",
                                label = label,
                                height = h,
                                fps = fps,
                                videoUrl = vs.content,
                                audioUrl = bestAudioUrl,
                                isMuxed = false,
                                formatName = vs.format?.name ?: "",
                                codecLabel = normalizeCodecLabel(vs.codec, vs.format),
                                mp4VideoUrl = mp4VideoUrlByLabel[label] ?: if (vs.format == MediaFormat.MPEG_4) vs.content else null
                            )
                        }
                    }
            }

            // 2. Muxed fallback / standard streams (typically 360p / 720p)
            info.videoStreams
                .filter { !it.content.isNullOrBlank() }
                .sortedWith(
                    compareByDescending<org.schabi.newpipe.extractor.stream.VideoStream> { it.height }
                        .thenByDescending { it.fps }
                        .thenByDescending { codecPreferenceRank(normalizeCodecLabel(it.codec, it.format), preferredCodec) }
                        .thenByDescending { it.bitrate }
                )
                .forEach { vs ->
                    val h = vs.height
                    if (h <= 0) return@forEach
                    val fps = if (vs.fps > 30) vs.fps else 30
                    val label = if (fps > 30) "${h}p${fps}" else "${h}p"
                    if (!qualityMap.containsKey(label)) {
                        qualityMap[label] = YouTubeQualityOption(
                            id = "${h}p_${fps}_muxed",
                            label = label,
                            height = h,
                            fps = fps,
                            videoUrl = vs.content,
                            audioUrl = null,
                            isMuxed = true,
                            formatName = vs.format?.name ?: "",
                            codecLabel = normalizeCodecLabel(vs.codec, vs.format)
                        )
                    }
                }

            val hlsUrl = info.hlsUrl?.takeIf { it.isNotBlank() }
            val qualities = qualityMap.values
                .sortedWith(compareByDescending<YouTubeQualityOption> { it.height }.thenByDescending { it.fps })
                .let { list ->
                    if (list.isEmpty() && hlsUrl != null) {
                        listOf(
                            YouTubeQualityOption(
                                id = "hls_auto",
                                label = if (isLive) "Live" else "Auto",
                                height = 720,
                                fps = 30,
                                videoUrl = hlsUrl,
                                audioUrl = null,
                                isMuxed = true,
                                formatName = "HLS"
                            )
                        )
                    } else {
                        list
                    }
                }

            require(qualities.isNotEmpty()) { "No playable YouTube streams found for this video" }

            val defaultIdx = if (preferredMaxHeight <= 0) {
                0
            } else {
                qualities.indexOfFirst { it.height <= preferredMaxHeight }
                    .takeIf { it >= 0 } ?: (qualities.size - 1)
            }

            val captions = info.subtitles
                .filter { !it.content.isNullOrBlank() }
                .groupBy { "${it.languageTag ?: "und"}_${it.isAutoGenerated}" }
                .values
                .mapNotNull { variants ->
                    val preferred = variants.firstOrNull { it.format == MediaFormat.VTT }
                        ?: variants.firstOrNull { it.format == MediaFormat.SRT }
                        ?: variants.firstOrNull()
                        ?: return@mapNotNull null

                    val rawUrl = preferred.content
                    val (resolvedUrl, ext) = when (preferred.format) {
                        MediaFormat.SRT -> rawUrl to "srt"
                        MediaFormat.VTT -> rawUrl to "vtt"
                        else -> {
                            val rewritten = when {
                                rawUrl.contains("fmt=") -> rawUrl.replace(Regex("fmt=[^&]+"), "fmt=vtt")
                                rawUrl.contains("?") -> "$rawUrl&fmt=vtt"
                                else -> "$rawUrl?fmt=vtt"
                            }
                            rewritten to "vtt"
                        }
                    }

                    val baseName = preferred.displayLanguageName ?: preferred.languageTag ?: "Captions"
                    val displayName = if (preferred.isAutoGenerated && !baseName.contains("auto", ignoreCase = true)) {
                        "$baseName (Auto)"
                    } else {
                        baseName
                    }

                    YouTubeCaption(
                        languageCode = preferred.languageTag ?: "und",
                        languageName = displayName,
                        url = resolvedUrl,
                        isAutoGenerated = preferred.isAutoGenerated,
                        extension = ext
                    )
                }

            val chapters = info.streamSegments
                .mapNotNull { seg ->
                    val title = seg.title?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    YouTubeChapter(
                        title = title,
                        startTimeMs = (seg.startTimeSeconds * 1000L).coerceAtLeast(0L)
                    )
                }

            val relatedVideos = info.relatedItems
                .filterIsInstance<StreamInfoItem>()
                .take(20)
                .mapNotNull { it.toSearchItem() }

            val thumb = info.thumbnails.maxByOrNull { it.width * it.height }?.url
            val videoId = info.id ?: YouTubeUrlParser.extractVideoId(canonicalUrl) ?: canonicalUrl

            YouTubeResolvedVideo(
                videoId = videoId,
                canonicalUrl = info.url ?: canonicalUrl,
                title = info.name ?: "YouTube Video",
                uploaderName = info.uploaderName ?: "",
                durationMs = if (info.duration > 0) info.duration * 1000L else 0L,
                thumbnailUrl = thumb,
                qualities = qualities,
                defaultQualityIndex = defaultIdx,
                captions = captions,
                chapters = chapters,
                relatedVideos = relatedVideos,
                isLive = isLive,
                hlsUrl = hlsUrl,
                audioOnlyUrl = downloadAudioUrl
            )
        }
    }

    suspend fun downloadCaptionsToCache(
        cacheDir: java.io.File,
        videoId: String,
        captions: List<YouTubeCaption>
    ): List<Pair<YouTubeCaption, String>> = withContext(Dispatchers.IO) {
        if (captions.isEmpty()) return@withContext emptyList()
        val subDir = java.io.File(cacheDir, "youtube_subs").also { it.mkdirs() }
        val client = okhttp3.OkHttpClient.Builder()
            .connectTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(12, java.util.concurrent.TimeUnit.SECONDS)
            .build()
        val orderedCaps = captions.sortedBy { it.isAutoGenerated }.take(8)
        orderedCaps.mapIndexedNotNull { idx, cap ->
            runCatching {
                NetworkPrivacyGate.assertAllowed("YouTube captions")
                val safeLang = cap.languageCode.replace(Regex("[^A-Za-z0-9_-]"), "_")
                val safeId = videoId.replace(Regex("[^A-Za-z0-9_-]"), "_")
                val outFile = java.io.File(subDir, "${safeId}_${safeLang}_$idx.${cap.extension}")
                val req = okhttp3.Request.Builder().url(cap.url).build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val bytes = resp.body?.bytes() ?: return@use null
                    if (bytes.isEmpty()) return@use null
                    outFile.writeBytes(bytes)
                    cap to outFile.absolutePath
                }
            }.getOrNull()
        }
    }
}
