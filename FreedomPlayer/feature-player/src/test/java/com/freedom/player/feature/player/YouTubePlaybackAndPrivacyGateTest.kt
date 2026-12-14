package com.freedom.player.feature.player

import com.freedom.player.core.data.StudioActionRegistry
import com.freedom.player.core.data.StudioCatalog
import com.freedom.player.core.data.StudioNestedToolsCatalog
import com.freedom.player.core.network.NetworkPrivacyGate
import com.freedom.player.core.network.PrivacyModeBlockedException
import com.freedom.player.core.network.youtube.YouTubeDownloaderService
import com.freedom.player.core.network.youtube.YouTubeExtractorService
import com.freedom.player.core.network.youtube.YouTubeQualityOption
import com.freedom.player.core.network.youtube.YouTubeResolvedVideo
import com.freedom.player.core.network.youtube.YouTubeSessionStore
import com.freedom.player.core.network.youtube.YouTubeUrlParser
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
    }
}
