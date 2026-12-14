package com.freedom.player.core.network.youtube

import com.freedom.player.core.network.NetworkPrivacyGate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.exceptions.AccountTerminatedException
import org.schabi.newpipe.extractor.exceptions.AgeRestrictedContentException
import org.schabi.newpipe.extractor.exceptions.ContentNotAvailableException
import org.schabi.newpipe.extractor.exceptions.GeographicRestrictionException
import org.schabi.newpipe.extractor.exceptions.PaidContentException
import org.schabi.newpipe.extractor.exceptions.PrivateContentException
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.exceptions.SignInConfirmNotBotException
import org.schabi.newpipe.extractor.exceptions.UnsupportedContentInCountryException
import org.schabi.newpipe.extractor.exceptions.YoutubeMusicPremiumContentException
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.AudioTrackType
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
        com.freedom.player.core.network.NetworkPrivacyHttp.newClientBuilder()
            .connectTimeout(8, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
            .build()
    }

    fun fetchThumbnailBytesBlocking(url: String): ByteArray? = runCatching {
        NetworkPrivacyGate.assertAllowed("YouTube thumbnail")
        val req = okhttp3.Request.Builder().url(url).build()
        thumbClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) null else resp.body?.bytes()
        }
    }.getOrNull()

    suspend fun fetchThumbnailBytes(url: String): ByteArray? = withContext(Dispatchers.IO) {
        fetchThumbnailBytesBlocking(url)
    }

    fun humanReadableErrorMessage(error: Throwable): String {
        return when (error) {
            is com.freedom.player.core.network.PrivacyModeBlockedException ->
                "Blocked: 100% Offline Privacy Mode is active"
            is SignInConfirmNotBotException ->
                "YouTube blocked this request (bot check). Try switching Wi-Fi, mobile data, or VPN."
            is ReCaptchaException ->
                "YouTube rate-limited this IP (HTTP 429). Try another network or wait a moment."
            is AgeRestrictedContentException ->
                "This video is age-restricted on YouTube and requires sign-in."
            is GeographicRestrictionException, is UnsupportedContentInCountryException ->
                "This YouTube video is unavailable in your region."
            is PrivateContentException ->
                "This YouTube video is private or unavailable."
            is PaidContentException, is YoutubeMusicPremiumContentException ->
                "This video requires a paid YouTube membership."
            is AccountTerminatedException, is ContentNotAvailableException ->
                "This video or channel is no longer available on YouTube."
            is java.net.UnknownHostException, is java.net.SocketTimeoutException, is java.io.IOException ->
                "Network error connecting to YouTube. Check your connection."
            else -> error.message?.takeIf { it.isNotBlank() && it.length <= 160 }
                ?: "Could not load YouTube video"
        }
    }

    fun cleanDescriptionText(rawHtmlOrText: String?): String {
        if (rawHtmlOrText.isNullOrBlank()) return ""
        return rawHtmlOrText
            .replace(Regex("(?i)<br\\s*/?>"), "\n")
            .replace(Regex("</?(p|div|li|tr)[^>]*>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<[^>]+>"), " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")
            .replace(Regex("[ \\t]+\\n"), "\n")
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()
    }

    /**
     * Parses fallback chapters from a video description when `info.streamSegments` is empty.
     */
    fun parseChaptersFromDescription(rawDescription: String?): List<YouTubeChapter> {
        val normalized = cleanDescriptionText(rawDescription)
        if (normalized.isBlank()) return emptyList()
        val lineRegex = Regex("""(?:^|\s)(\d{1,2}:)?(\d{1,2}):(\d{2})\b\s*[-–—|•·]*\s*(.+)$""")
        val parsed = mutableListOf<YouTubeChapter>()
        for (rawLine in normalized.lineSequence()) {
            val line = rawLine.trim()
            if (line.isBlank()) continue
            val m = lineRegex.find(line) ?: continue
            val hours = m.groupValues[1].trimEnd(':').toLongOrNull() ?: 0L
            val mins = m.groupValues[2].toLongOrNull() ?: continue
            val secs = m.groupValues[3].toLongOrNull() ?: continue
            if (secs >= 60L || (hours > 0L && mins >= 60L)) continue
            val title = m.groupValues[4].trim().trim('-', '–', '—', '|', '•', '·').trim()
            if (title.isBlank()) continue
            val timeMs = (hours * 3600L + mins * 60L + secs) * 1000L
            parsed.add(YouTubeChapter(title = title, startTimeMs = timeMs))
        }
        val sorted = parsed.distinctBy { it.startTimeMs }.sortedBy { it.startTimeMs }
        return if (sorted.size >= 2) sorted else emptyList()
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

    data class YouTubeSearchPageResult(
        val items: List<YouTubeSearchItem>,
        val hasMore: Boolean
    )

    private val searchNextPages = java.util.concurrent.ConcurrentHashMap<String, Page>()

    suspend fun searchVideosPaged(query: String): Result<YouTubeSearchPageResult> =
        withContext(Dispatchers.IO) {
            try {
                NetworkPrivacyGate.assertAllowed("YouTube search")
                val trimmed = query.trim()
                if (trimmed.isEmpty()) return@withContext Result.success(YouTubeSearchPageResult(emptyList(), false))

                ensureInitialized()
                val yt = ServiceList.YouTube
                val searchHandler = yt.getSearchQHFactory().fromQuery(trimmed)
                val info = SearchInfo.getInfo(yt, searchHandler)
                val key = trimmed.lowercase()
                val nextPage = info.nextPage
                if (nextPage != null && Page.isValid(nextPage)) {
                    searchNextPages[key] = nextPage
                } else {
                    searchNextPages.remove(key)
                }
                val items = info.relatedItems
                    .filterIsInstance<StreamInfoItem>()
                    .mapNotNull { it.toSearchItem() }
                Result.success(YouTubeSearchPageResult(items, searchNextPages.containsKey(key)))
            } catch (e: Throwable) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                if (e is com.freedom.player.core.network.PrivacyModeBlockedException) {
                    Result.failure(e)
                } else {
                    Result.failure(IllegalStateException(humanReadableErrorMessage(e), e))
                }
            }
        }

    suspend fun loadMoreSearchVideos(query: String): Result<YouTubeSearchPageResult> =
        withContext(Dispatchers.IO) {
            try {
                NetworkPrivacyGate.assertAllowed("YouTube search load more")
                val trimmed = query.trim()
                val key = trimmed.lowercase()
                val page = searchNextPages[key]
                    ?: return@withContext Result.success(YouTubeSearchPageResult(emptyList(), false))

                ensureInitialized()
                val yt = ServiceList.YouTube
                val searchHandler = yt.getSearchQHFactory().fromQuery(trimmed)
                val more = SearchInfo.getMoreItems(yt, searchHandler, page)
                val nextPage = more.nextPage
                if (nextPage != null && Page.isValid(nextPage)) {
                    searchNextPages[key] = nextPage
                } else {
                    searchNextPages.remove(key)
                }
                val items = more.items
                    .filterIsInstance<StreamInfoItem>()
                    .mapNotNull { it.toSearchItem() }
                Result.success(YouTubeSearchPageResult(items, searchNextPages.containsKey(key)))
            } catch (e: Throwable) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                if (e is com.freedom.player.core.network.PrivacyModeBlockedException) {
                    Result.failure(e)
                } else {
                    Result.failure(IllegalStateException(humanReadableErrorMessage(e), e))
                }
            }
        }

    suspend fun searchVideos(query: String, maxResults: Int = 25): Result<List<YouTubeSearchItem>> =
        withContext(Dispatchers.IO) {
            try {
                NetworkPrivacyGate.assertAllowed("YouTube search")
                val trimmed = query.trim()
                if (trimmed.isEmpty()) return@withContext Result.success(emptyList())

                ensureInitialized()
                val yt = ServiceList.YouTube
                val searchHandler = yt.getSearchQHFactory().fromQuery(trimmed)
                val info = SearchInfo.getInfo(yt, searchHandler)

                Result.success(
                    info.relatedItems
                        .filterIsInstance<StreamInfoItem>()
                        .take(maxResults)
                        .mapNotNull { it.toSearchItem() }
                )
            } catch (e: Throwable) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                if (e is com.freedom.player.core.network.PrivacyModeBlockedException) {
                    Result.failure(e)
                } else {
                    Result.failure(IllegalStateException(humanReadableErrorMessage(e), e))
                }
            }
        }

    suspend fun resolveVideo(
        urlOrId: String,
        preferredMaxHeight: Int = 1080,
        preferredCodec: String = "auto"
    ): Result<YouTubeResolvedVideo> = withContext(Dispatchers.IO) {
        try {
            NetworkPrivacyGate.assertAllowed("YouTube stream extraction")
            ensureInitialized()

            val canonicalUrl = YouTubeUrlParser.canonicalWatchUrl(urlOrId)
            val info = StreamInfo.getInfo(ServiceList.YouTube, canonicalUrl)

            val isLive = info.streamType == StreamType.LIVE_STREAM ||
                info.streamType == StreamType.AUDIO_LIVE_STREAM

            val audioTracks = extractGroupedAudioTracks(info.audioStreams)
            val bestAudioTrack = audioTracks.firstOrNull()
            val bestAudioUrl = bestAudioTrack?.url
            val downloadAudioUrl = bestAudioTrack?.m4aUrl ?: bestAudioUrl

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

            val streamSegmentChapters = info.streamSegments
                .mapNotNull { seg ->
                    val title = seg.title?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    YouTubeChapter(
                        title = title,
                        startTimeMs = (seg.startTimeSeconds * 1000L).coerceAtLeast(0L),
                        previewUrl = seg.previewUrl?.takeIf { it.isNotBlank() }
                    )
                }
            val chapters = if (streamSegmentChapters.isNotEmpty()) {
                streamSegmentChapters
            } else {
                parseChaptersFromDescription(info.description?.content)
            }

            val storyboardFramesets = runCatching { info.previewFrames }.getOrDefault(emptyList())
                .filter { fs ->
                    fs.urls.isNotEmpty() &&
                        fs.frameWidth > 0 &&
                        fs.frameHeight > 0 &&
                        fs.durationPerFrame > 0 &&
                        fs.framesPerPageX > 0 &&
                        fs.framesPerPageY > 0
                }
                .sortedByDescending { it.frameWidth * it.frameHeight }
                .map { fs ->
                    YouTubeStoryboardFrameset(
                        urls = fs.urls,
                        frameWidth = fs.frameWidth,
                        frameHeight = fs.frameHeight,
                        totalCount = fs.totalCount,
                        durationPerFrameMs = fs.durationPerFrame,
                        framesPerPageX = fs.framesPerPageX,
                        framesPerPageY = fs.framesPerPageY
                    )
                }

            val relatedVideos = info.relatedItems
                .filterIsInstance<StreamInfoItem>()
                .take(40)
                .mapNotNull { it.toSearchItem() }

            val thumb = info.thumbnails.maxByOrNull { it.width * it.height }?.url
            val videoId = info.id ?: YouTubeUrlParser.extractVideoId(canonicalUrl) ?: canonicalUrl

            val cleanDesc = cleanDescriptionText(info.description?.content)
            val uploadDateText = info.textualUploadDate?.takeIf { it.isNotBlank() } ?: ""

            Result.success(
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
                    audioTracks = audioTracks,
                    chapters = chapters,
                    storyboardFramesets = storyboardFramesets,
                    relatedVideos = relatedVideos,
                    isLive = isLive,
                    hlsUrl = hlsUrl,
                    audioOnlyUrl = downloadAudioUrl,
                    description = cleanDesc,
                    viewCount = info.viewCount,
                    uploadDateText = uploadDateText
                )
            )
        } catch (e: Throwable) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            if (e is com.freedom.player.core.network.PrivacyModeBlockedException) {
                Result.failure(e)
            } else {
                Result.failure(IllegalStateException(humanReadableErrorMessage(e), e))
            }
        }
    }

    suspend fun downloadCaptionsToCache(
        cacheDir: java.io.File,
        videoId: String,
        captions: List<YouTubeCaption>
    ): List<Pair<YouTubeCaption, String>> = withContext(Dispatchers.IO) {
        if (captions.isEmpty()) return@withContext emptyList()
        val subDir = java.io.File(cacheDir, "youtube_subs").also { it.mkdirs() }
        val client = com.freedom.player.core.network.NetworkPrivacyHttp.newClientBuilder()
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
                val req = okhttp3.Request.Builder()
                    .url(cap.url)
                    .header("User-Agent", YouTubeDownloaderImpl.USER_AGENT)
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        android.util.Log.w("YouTubeExtractor", "Caption HTTP ${resp.code} for ${cap.languageCode}")
                        return@use null
                    }
                    val bytes = resp.body?.bytes()
                    if (bytes == null || bytes.isEmpty()) {
                        android.util.Log.w("YouTubeExtractor", "Empty caption body for ${cap.languageCode}")
                        return@use null
                    }
                    outFile.writeBytes(bytes)
                    cap to outFile.absolutePath
                }
            }.onFailure { err ->
                android.util.Log.w("YouTubeExtractor", "Caption download failed for ${cap.languageCode}: ${err.message}")
            }.getOrNull()
        }
    }

    internal fun audioTrackPriorityRank(
        trackType: AudioTrackType?,
        trackName: String?
    ): Int {
        val lowerName = trackName?.lowercase().orEmpty()
        return when {
            trackType == AudioTrackType.ORIGINAL -> 4
            lowerName.contains("original") -> 3
            trackType == null -> 2
            trackType == AudioTrackType.SECONDARY -> 1
            else -> 0 // DUBBED, DESCRIPTIVE
        }
    }

    private fun extractGroupedAudioTracks(streams: List<AudioStream>): List<YouTubeAudioTrack> {
        val valid = streams.filter { !it.content.isNullOrBlank() }
        if (valid.isEmpty()) return emptyList()

        val grouped = valid.groupBy { s ->
            val localeTag = s.audioLocale?.toLanguageTag().orEmpty()
            val typeTag = s.audioTrackType?.name.orEmpty()
            val nameTag = s.audioTrackName?.trim().orEmpty()
            val idTag = s.audioTrackId?.trim().orEmpty()
            if (localeTag.isBlank() && typeTag.isBlank() && nameTag.isBlank()) {
                "default"
            } else {
                "$localeTag|$typeTag|$nameTag|$idTag"
            }
        }

        data class RankedTrack(val rank: Int, val bitrate: Int, val track: YouTubeAudioTrack)

        val tracks = grouped.entries.mapNotNull { (groupKey, variants) ->
            val sorted = variants.sortedWith(
                compareByDescending<AudioStream> {
                    it.format == MediaFormat.M4A || it.format == MediaFormat.WEBMA_OPUS
                }.thenByDescending { it.averageBitrate }
            )
            val best = sorted.firstOrNull() ?: return@mapNotNull null
            val m4aBest = sorted.firstOrNull { it.format == MediaFormat.M4A }

            val rank = audioTrackPriorityRank(best.audioTrackType, best.audioTrackName)
            val isOrig = best.audioTrackType == AudioTrackType.ORIGINAL ||
                best.audioTrackName?.contains("original", ignoreCase = true) == true

            val langCode = best.audioLocale?.toLanguageTag().orEmpty()
            val rawName = best.audioTrackName?.trim()?.takeIf { it.isNotBlank() }
                ?: best.audioLocale?.getDisplayName(java.util.Locale.ENGLISH)?.takeIf { it.isNotBlank() }
            val typeSuffix = when (best.audioTrackType) {
                AudioTrackType.ORIGINAL -> "Original"
                AudioTrackType.DUBBED -> "Dubbed"
                AudioTrackType.DESCRIPTIVE -> "Audio Description"
                AudioTrackType.SECONDARY -> "Secondary"
                null -> ""
            }
            val displayLabel = when {
                rawName != null && typeSuffix.isNotBlank() &&
                    !rawName.contains(typeSuffix, ignoreCase = true) -> "$rawName ($typeSuffix)"
                rawName != null -> rawName
                typeSuffix.isNotBlank() -> typeSuffix
                else -> "Original Audio"
            }
            val codecLabel = when (best.format) {
                MediaFormat.M4A -> "M4A / AAC"
                MediaFormat.WEBMA_OPUS -> "OPUS"
                else -> best.format?.name ?: "Audio"
            }
            RankedTrack(
                rank = rank,
                bitrate = best.averageBitrate,
                track = YouTubeAudioTrack(
                    id = best.audioTrackId?.takeIf { it.isNotBlank() } ?: groupKey,
                    label = displayLabel,
                    languageCode = langCode,
                    trackType = best.audioTrackType?.name ?: "",
                    url = best.content,
                    m4aUrl = m4aBest?.content,
                    codecLabel = codecLabel,
                    isOriginal = isOrig
                )
            )
        }

        return tracks
            .sortedWith(
                compareByDescending<RankedTrack> { it.rank }
                    .thenByDescending { it.bitrate }
                    .thenBy { it.track.label }
            )
            .map { it.track }
    }
}
