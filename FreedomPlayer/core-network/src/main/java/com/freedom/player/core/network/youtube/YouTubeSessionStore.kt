package com.freedom.player.core.network.youtube

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

data class YouTubePlaybackSession(
    val resolved: YouTubeResolvedVideo,
    val activeQualityIndex: Int
) {
    val activeQuality: YouTubeQualityOption?
        get() = resolved.qualities.getOrNull(activeQualityIndex) ?: resolved.activeDefaultQuality
}

/**
 * Thread-safe in-memory registry mapping active YouTube stream URLs and canonical URLs
 * to their [YouTubeResolvedVideo] metadata, DASH audio URLs, captions, chapters, and selected quality.
 */
object YouTubeSessionStore {
    private val sessionsByUrl = ConcurrentHashMap<String, YouTubePlaybackSession>()
    private val _activeSession = MutableStateFlow<YouTubePlaybackSession?>(null)
    val activeSession: StateFlow<YouTubePlaybackSession?> = _activeSession.asStateFlow()

    fun registerResolvedVideo(resolved: YouTubeResolvedVideo, qualityIndex: Int = resolved.defaultQualityIndex): YouTubePlaybackSession {
        val clampedIdx = qualityIndex.coerceIn(0, (resolved.qualities.size - 1).coerceAtLeast(0))
        val session = YouTubePlaybackSession(resolved = resolved, activeQualityIndex = clampedIdx)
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

    fun getSession(videoPathOrCanonical: String?): YouTubePlaybackSession? {
        if (videoPathOrCanonical.isNullOrBlank()) return null
        return sessionsByUrl[videoPathOrCanonical]
            ?: sessionsByUrl[videoPathOrCanonical.trimEnd('/')]
    }

    fun getAudioUrlForPath(videoPath: String?): String? {
        return getSession(videoPath)?.activeQuality?.audioUrl
    }

    fun clear() {
        sessionsByUrl.clear()
        _activeSession.value = null
    }
}
