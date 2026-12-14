package com.freedom.player.feature.player

import com.freedom.player.core.data.StudioActionRegistry
import com.freedom.player.core.data.StudioCatalog
import com.freedom.player.core.data.StudioNestedToolsCatalog
import com.freedom.player.core.network.NetworkPrivacyGate
import com.freedom.player.core.network.NetworkPrivacyHttp
import com.freedom.player.core.network.PrivacyModeBlockedException
import com.freedom.player.core.network.youtube.YouTubeAudioTrack
import com.freedom.player.core.network.youtube.YouTubeChapter
import com.freedom.player.core.network.youtube.YouTubeDownloaderService
import com.freedom.player.core.network.youtube.YouTubeExtractorService
import com.freedom.player.core.network.youtube.YouTubePlaybackSession
import com.freedom.player.core.network.youtube.YouTubeQualityOption
import com.freedom.player.core.network.youtube.YouTubeResolvedVideo
import com.freedom.player.core.network.youtube.YouTubeSessionStore
import com.freedom.player.core.network.youtube.YouTubeStoryboardFrameset
import com.freedom.player.core.network.youtube.YouTubeUrlParser
import com.freedom.player.core.playback.MpvChapter
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class YouTubePlaybackAndPrivacyGateTest {

    @After
    fun tearDown() {
        NetworkPrivacyGate.setPrivacyMode(true)
        YouTubeSessionStore.clear()
    }

    @Test
    fun urlParser_recognizesSupportedYouTubeUrlsAndShareText() {
        assertTrue(YouTubeUrlParser.isYouTubeUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertTrue(YouTubeUrlParser.isYouTubeUrl("https://youtu.be/dQw4w9WgXcQ?t=42"))
        assertTrue(YouTubeUrlParser.isYouTubeUrl("https://m.youtube.com/shorts/abcDEF12345"))
        assertTrue(YouTubeUrlParser.isYouTubeUrl("https://youtube.com/live/xyz98765432"))
        assertFalse(YouTubeUrlParser.isYouTubeUrl("https://vimeo.com/123456"))
        assertFalse(YouTubeUrlParser.isYouTubeUrl("/storage/emulated/0/Movies/test.mp4"))

        val shared = "Watch this! https://youtu.be/dQw4w9WgXcQ."
        assertEquals("https://youtu.be/dQw4w9WgXcQ", YouTubeUrlParser.extractYouTubeUrlFromText(shared))
        assertEquals("dQw4w9WgXcQ", YouTubeUrlParser.extractVideoId(shared))
    }

    @Test
    fun privacyGate_blocksYouTubeSearchAndResolveWhenOfflineModeIsActive() = runBlocking {
        NetworkPrivacyGate.setPrivacyMode(true)

        val searchResult = YouTubeExtractorService.searchVideos("test")
        assertTrue(searchResult.isFailure)
        assertTrue(searchResult.exceptionOrNull() is PrivacyModeBlockedException)

        val pagedResult = YouTubeExtractorService.searchVideosPaged("test")
        assertTrue(pagedResult.isFailure)
        assertTrue(pagedResult.exceptionOrNull() is PrivacyModeBlockedException)

        val moreResult = YouTubeExtractorService.loadMoreSearchVideos("test")
        assertTrue(moreResult.isFailure)
        assertTrue(moreResult.exceptionOrNull() is PrivacyModeBlockedException)

        val resolveResult = YouTubeExtractorService.resolveVideo("https://youtu.be/dQw4w9WgXcQ")
        assertTrue(resolveResult.isFailure)
        assertTrue(resolveResult.exceptionOrNull() is PrivacyModeBlockedException)
    }

    @Test
    fun sessionStore_tracksQualitySwitchAndDashAudioUrl() {
        val resolved = YouTubeResolvedVideo(
            videoId = "dQw4w9WgXcQ",
            canonicalUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            title = "Sample Video",
            uploaderName = "Channel",
            durationMs = 120_000L,
            qualities = listOf(
                YouTubeQualityOption(
                    id = "1080p_dash",
                    label = "1080p",
                    height = 1080,
                    videoUrl = "https://cdn.example.com/1080.mp4",
                    audioUrl = "https://cdn.example.com/audio.m4a",
                    isMuxed = false
                ),
                YouTubeQualityOption(
                    id = "720p_muxed",
                    label = "720p",
                    height = 720,
                    videoUrl = "https://cdn.example.com/720.mp4",
                    audioUrl = null,
                    isMuxed = true
                )
            ),
            defaultQualityIndex = 0
        )

        val initial = YouTubeSessionStore.registerResolvedVideo(resolved)
        assertEquals("1080p", initial.activeQuality?.label)
        assertEquals(
            "https://cdn.example.com/audio.m4a",
            YouTubeSessionStore.getAudioUrlForPath("https://cdn.example.com/1080.mp4")
        )

        val switched = YouTubeSessionStore.selectQuality("https://cdn.example.com/1080.mp4", 1)
        assertNotNull(switched)
        assertEquals("720p", switched?.activeQuality?.label)
        assertNull(YouTubeSessionStore.getAudioUrlForPath("https://cdn.example.com/720.mp4"))

        YouTubeSessionStore.clear()
        assertNull(YouTubeSessionStore.getSession("https://cdn.example.com/720.mp4"))
    }

    @Test
    fun layoutStudio_registersQualityToken() {
        assertTrue(StudioCatalog.Action.ALL.any { it.id == "quality" })
        assertTrue(StudioNestedToolsCatalog.ALL_AVAILABLE_TOOLS.any { it.first == "quality" })
        assertTrue(StudioActionRegistry.isStatefulAction("quality"))
        assertFalse(StudioActionRegistry.supportsMorphFill("quality"))
    }

    @Test
    fun downloader_blocksWhenPrivacyModeIsActive() = runBlocking {
        NetworkPrivacyGate.setPrivacyMode(true)
        val resolved = YouTubeResolvedVideo(
            videoId = "dQw4w9WgXcQ",
            canonicalUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            title = "Sample Video",
            uploaderName = "Channel",
            durationMs = 120_000L,
            qualities = listOf(
                YouTubeQualityOption(
                    id = "720p_muxed",
                    label = "720p",
                    height = 720,
                    videoUrl = "https://cdn.example.com/720.mp4",
                    isMuxed = true
                )
            )
        )
        val ctx = org.robolectric.RuntimeEnvironment.getApplication()
        val result = YouTubeDownloaderService.downloadYouTubeMedia(
            context = ctx,
            resolved = resolved,
            quality = resolved.qualities.first(),
            onProgress = { _, _ -> }
        )
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is PrivacyModeBlockedException)

        val bgResult = YouTubeDownloaderService.enqueueBackgroundDownload(
            context = ctx,
            resolved = resolved,
            quality = resolved.qualities.first()
        )
        assertTrue(bgResult.isFailure)
        assertTrue(bgResult.exceptionOrNull() is PrivacyModeBlockedException)
        assertEquals(0, YouTubeDownloaderService.activeDownloadCount())
    }

    @Test
    fun descriptionChapterFallback_parsesTimestampsAndPreservesEffectiveChapters() {
        val desc = """
            Check out the sections:<br>
            0:00 Intro<br>
            1:25 - Deep Dive<br>
            1:02:10 Wrap Up
        """.trimIndent()
        val parsed = YouTubeExtractorService.parseChaptersFromDescription(desc)
        assertEquals(3, parsed.size)
        assertEquals("Intro", parsed[0].title)
        assertEquals(0L, parsed[0].startTimeMs)
        assertEquals("Deep Dive", parsed[1].title)
        assertEquals(85_000L, parsed[1].startTimeMs)
        assertEquals("Wrap Up", parsed[2].title)
        assertEquals(3_730_000L, parsed[2].startTimeMs)

        val state = PlayerState(
            videoTitle = "Sample Video",
            videoPath = "https://cdn.example.com/720.mp4",
            initialPositionMs = 0L
        )
        state.embeddedChapters = parsed.map { MpvChapter(it.title, it.startTimeMs) }
        state.refreshEffectiveChapters()
        assertEquals(3, state.chapters.size)
        assertEquals("Deep Dive", state.chapters[1].title)
    }

    @Test
    fun chapterThumbnails_blockedWhenPrivacyModeIsActive() {
        NetworkPrivacyGate.setPrivacyMode(true)
        val resolved = YouTubeResolvedVideo(
            videoId = "dQw4w9WgXcQ",
            canonicalUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            title = "Sample Video",
            uploaderName = "Channel",
            durationMs = 120_000L,
            qualities = listOf(
                YouTubeQualityOption(
                    id = "720p_muxed",
                    label = "720p",
                    height = 720,
                    videoUrl = "https://cdn.example.com/720.mp4",
                    isMuxed = true
                )
            ),
            chapters = listOf(
                YouTubeChapter(
                    title = "Intro",
                    startTimeMs = 0L,
                    previewUrl = "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg"
                )
            ),
            storyboardFramesets = listOf(
                YouTubeStoryboardFrameset(
                    urls = listOf("https://i.ytimg.com/sb/dQw4w9WgXcQ/storyboard.jpg"),
                    frameWidth = 160,
                    frameHeight = 90,
                    totalCount = 10,
                    durationPerFrameMs = 2000,
                    framesPerPageX = 5,
                    framesPerPageY = 5
                )
            )
        )
        val session = YouTubeSessionStore.registerResolvedVideo(resolved)
        assertNull(FrameThumbnailer.extractYouTubeThumbnailBlocking(session, 0L))
    }

    @Test
    fun errorClassification_andSessionExpiryBehaveCleanly() {
        assertTrue(
            YouTubeExtractorService.humanReadableErrorMessage(PrivacyModeBlockedException("blocked"))
                .contains("Privacy Mode", ignoreCase = true)
        )
        assertTrue(
            YouTubeExtractorService.humanReadableErrorMessage(java.net.UnknownHostException("offline"))
                .contains("Network error", ignoreCase = true)
        )
        assertEquals(
            "Age gate notice",
            YouTubeExtractorService.humanReadableErrorMessage(IllegalStateException("Age gate notice"))
        )
        assertEquals(
            "Line 1\n0:30 Chapter A & B",
            YouTubeExtractorService.cleanDescriptionText("Line 1<br>0:30 Chapter A &amp; B")
        )

        val resolved = YouTubeResolvedVideo(
            videoId = "dQw4w9WgXcQ",
            canonicalUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            title = "Sample Video",
            uploaderName = "Channel",
            durationMs = 60_000L,
            qualities = listOf(
                YouTubeQualityOption("720p", "720p", 720, videoUrl = "https://cdn.example.com/720.mp4", isMuxed = true)
            )
        )
        val fresh = YouTubePlaybackSession(resolved, 0, resolvedAtMs = System.currentTimeMillis())
        val expired = YouTubePlaybackSession(resolved, 0, resolvedAtMs = System.currentTimeMillis() - 5 * 60 * 60 * 1000L)
        assertFalse(fresh.isExpired())
        assertTrue(expired.isExpired())
    }

    @Test
    fun sessionStore_defaultsToOriginalAudioAndPersistsLanguageSelectionAcrossQualitySwitch() {
        val origAudio = YouTubeAudioTrack(
            id = "en.orig",
            label = "English (Original)",
            languageCode = "en",
            trackType = "ORIGINAL",
            url = "https://cdn.example.com/audio_en.m4a",
            m4aUrl = "https://cdn.example.com/audio_en.m4a",
            codecLabel = "M4A / AAC",
            isOriginal = true
        )
        val arDub = YouTubeAudioTrack(
            id = "ar.dub",
            label = "Arabic (Dubbed)",
            languageCode = "ar",
            trackType = "DUBBED",
            url = "https://cdn.example.com/audio_ar.m4a",
            m4aUrl = "https://cdn.example.com/audio_ar.m4a",
            codecLabel = "M4A / AAC",
            isOriginal = false
        )
        val resolved = YouTubeResolvedVideo(
            videoId = "abc12345678",
            canonicalUrl = "https://www.youtube.com/watch?v=abc12345678",
            title = "Multi Audio Video",
            uploaderName = "Channel",
            durationMs = 120_000L,
            qualities = listOf(
                YouTubeQualityOption("1080p", "1080p", 1080, videoUrl = "https://cdn.example.com/1080.mp4", audioUrl = origAudio.url, isMuxed = false),
                YouTubeQualityOption("720p", "720p", 720, videoUrl = "https://cdn.example.com/720.mp4", audioUrl = origAudio.url, isMuxed = false)
            ),
            audioTracks = listOf(origAudio, arDub)
        )

        val session = YouTubeSessionStore.registerResolvedVideo(resolved)
        assertEquals(0, session.activeAudioTrackIndex)
        assertEquals(origAudio.url, YouTubeSessionStore.getAudioUrlForPath("https://cdn.example.com/1080.mp4"))

        val dubbedSession = YouTubeSessionStore.selectAudioTrack("https://cdn.example.com/1080.mp4", 1)
        assertNotNull(dubbedSession)
        assertEquals(1, dubbedSession?.activeAudioTrackIndex)
        assertEquals(arDub.url, YouTubeSessionStore.getAudioUrlForPath("https://cdn.example.com/1080.mp4"))

        val switchedQ = YouTubeSessionStore.selectQuality("https://cdn.example.com/1080.mp4", 1)
        assertEquals(1, switchedQ?.activeAudioTrackIndex)
        assertEquals(arDub.url, YouTubeSessionStore.getAudioUrlForPath("https://cdn.example.com/720.mp4"))

        assertEquals("yt:abc12345678", YouTubeSessionStore.getStableStorageKey("https://cdn.example.com/1080.mp4"))
        assertEquals("yt:abc12345678", YouTubeSessionStore.getStableStorageKey("https://cdn.example.com/720.mp4"))
        assertEquals("yt:abc12345678", YouTubeSessionStore.getStableStorageKey("https://www.youtube.com/watch?v=abc12345678"))
        assertEquals("/storage/emulated/0/Movies/clip.mp4", YouTubeSessionStore.getStableStorageKey("/storage/emulated/0/Movies/clip.mp4"))
    }

    @Test
    fun networkPrivacyHttp_blocksOkHttpAndHttpUrlConnectionWhenPrivacyModeOn() {
        NetworkPrivacyGate.setPrivacyMode(true)
        var okHttpBlocked = false
        try {
            NetworkPrivacyHttp.probeHttpGet("https://example.com")
        } catch (e: com.freedom.player.core.network.PrivacyBlockedIOException) {
            okHttpBlocked = true
            assertTrue(e.cause is PrivacyModeBlockedException)
        }
        assertTrue("Expected OkHttp call through NetworkPrivacyHttp to throw PrivacyBlockedIOException", okHttpBlocked)

        var urlConnBlocked = false
        try {
            NetworkPrivacyHttp.openHttpConnection(java.net.URL("https://example.com"))
        } catch (e: PrivacyModeBlockedException) {
            urlConnBlocked = true
        }
        assertTrue("Expected openHttpConnection through NetworkPrivacyHttp to throw PrivacyModeBlockedException", urlConnBlocked)
    }
}
