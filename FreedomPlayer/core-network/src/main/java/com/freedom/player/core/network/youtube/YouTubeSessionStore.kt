package com.freedom.player.core.network.youtube

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

data class YouTubePlaybackSession(
    val resolved: YouTubeResolvedVideo,
    val activeQualityIndex: Int,
    val resolvedAtMs: Long = System.currentTimeMillis(),
    val activeAudioTrackIndex: Int = 0
) {
    val activeQuality: YouTubeQualityOption?
        get() = resolved.qualities.getOrNull(activeQualityIndex) ?: resolved.activeDefaultQuality

    val activeAudioTrack: YouTubeAudioTrack?
        get() = resolved.audioTracks.getOrNull(activeAudioTrackIndex) ?: resolved.audioTracks.firstOrNull()

    fun isExpired(ttlMs: Long = 4 * 60 * 60 * 1000L): Boolean =
        (System.currentTimeMillis() - resolvedAtMs) > ttlMs
}

/**
 * Thread-safe in-memory registry mapping active YouTube stream URLs and canonical URLs
 * to their [YouTubeResolvedVideo] metadata, DASH audio URLs, captions, chapters, and selected quality.
 */
object YouTubeSessionStore {
    private val sessionsByUrl = ConcurrentHashMap<String, YouTubePlaybackSession>()
    private val _activeSession = MutableStateFlow<YouTubePlaybackSession?>(null)
    val activeSession: StateFlow<YouTubePlaybackSession?> = _activeSession.asStateFlow()

    fun registerResolvedVideo(
        resolved: YouTubeResolvedVideo,
        qualityIndex: Int = resolved.defaultQualityIndex,
        audioTrackIndex: Int = 0
    ): YouTubePlaybackSession {
        val clampedIdx = qualityIndex.coerceIn(0, (resolved.qualities.size - 1).coerceAtLeast(0))
        val clampedAudioIdx = audioTrackIndex.coerceIn(0, (resolved.audioTracks.size - 1).coerceAtLeast(0))
        val session = YouTubePlaybackSession(
            resolved = resolved,
            activeQualityIndex = clampedIdx,
            activeAudioTrackIndex = clampedAudioIdx
        )
        sessionsByUrl[resolved.canonicalUrl] = session
        resolved.qualities.forEach { q ->
            sessionsByUrl[q.videoUrl] = session
        }
        _activeSession.value = session
        return session
    }

    fun selectQuality(videoPathOrCanonical: String?, qualityIndex: Int): YouTubePlaybackSession? {
        val current = getSession(videoPathOrCanonical) ?: return null
        val clampedIdx = qualityIndex.coerceIn(0, (current.resolved.qualities.size - 1).coerceAtLeast(0))
        val updated = current.copy(activeQualityIndex = clampedIdx)
        sessionsByUrl[updated.resolved.canonicalUrl] = updated
        updated.resolved.qualities.forEach { q ->
            sessionsByUrl[q.videoUrl] = updated
        }
        _activeSession.value = updated
        return updated
    }

    fun selectAudioTrack(videoPathOrCanonical: String?, audioTrackIndex: Int): YouTubePlaybackSession? {
        val current = getSession(videoPathOrCanonical) ?: return null
        val clampedAudioIdx = audioTrackIndex.coerceIn(0, (current.resolved.audioTracks.size - 1).coerceAtLeast(0))
        val updated = current.copy(activeAudioTrackIndex = clampedAudioIdx)
        sessionsByUrl[updated.resolved.canonicalUrl] = updated
        updated.resolved.qualities.forEach { q ->
            sessionsByUrl[q.videoUrl] = updated
        }
        _activeSession.value = updated
        return updated
    }

    fun getSession(videoPathOrCanonical: String?): YouTubePlaybackSession? {
        if (videoPathOrCanonical.isNullOrBlank()) return null
        return sessionsByUrl[videoPathOrCanonical]
            ?: sessionsByUrl[videoPathOrCanonical.trimEnd('/')]
    }

    fun getAudioUrlForPath(videoPath: String?): String? {
        val session = getSession(videoPath) ?: return null
        return session.activeAudioTrack?.url ?: session.activeQuality?.audioUrl
    }

    /**
     * Returns a stable persistence key (`yt:<videoId>`) for active YouTube streams so
     * bookmarks, custom chapters, and watch state survive CDN URL expiry and quality switches.
     */
    fun getStableStorageKey(videoPathOrCanonical: String?): String? {
        if (videoPathOrCanonical.isNullOrBlank()) return null
        val session = getSession(videoPathOrCanonical)
        if (session != null) return "yt:${session.resolved.videoId}"
        val ytId = YouTubeUrlParser.extractVideoId(videoPathOrCanonical)
        return if (ytId != null && YouTubeUrlParser.isYouTubeUrl(videoPathOrCanonical)) {
            "yt:$ytId"
        } else {
            videoPathOrCanonical
        }
    }

    fun clear() {
        sessionsByUrl.clear()
        _activeSession.value = null
    }
}
