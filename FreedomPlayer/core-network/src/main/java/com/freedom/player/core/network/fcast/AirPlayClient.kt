package com.freedom.player.core.network.fcast

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Client for AirPlay video receivers (Apple TV, AirPlay-enabled Smart TVs like Roku/Samsung/LG).
 * Communicates via standard AirPlay HTTP commands on port 7000.
 */
class AirPlayClient(override val device: CastDevice) : ICastClient {

    private val baseUrl = "http://${device.host}:${device.port}"

    override suspend fun connect() = withContext(Dispatchers.IO) {
        com.freedom.player.core.network.NetworkPrivacyGate.assertAllowed("AirPlay connection")
        // Ping /server-info to verify connection
        runCatching {
            val url = URL("$baseUrl/server-info")
            val conn = com.freedom.player.core.network.NetworkPrivacyHttp.openHttpConnection(url)
            conn.connectTimeout = 3000
            conn.readTimeout = 3000
            conn.requestMethod = "GET"
            conn.responseCode
            conn.disconnect()
        }.getOrNull()
        Unit
    }

    private val _playbackStatus = kotlinx.coroutines.flow.MutableStateFlow<CastPlaybackStatus?>(null)
    override val playbackStatus: kotlinx.coroutines.flow.StateFlow<CastPlaybackStatus?> = _playbackStatus

    override suspend fun play(mediaUrl: String, container: String, startSeconds: Double, speed: Double, subtitleUrl: String?) =
        withContext(Dispatchers.IO) {
            com.freedom.player.core.network.NetworkPrivacyGate.assertAllowed("AirPlay playback")
            _playbackStatus.value = CastPlaybackStatus(timeSeconds = startSeconds, durationSeconds = 0.0, isPlaying = true)
            val url = URL("$baseUrl/play")
            val conn = com.freedom.player.core.network.NetworkPrivacyHttp.openHttpConnection(url)
            conn.connectTimeout = 5000
            conn.readTimeout = 5000
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "text/parameters")
            conn.setRequestProperty("User-Agent", "MediaControl/1.0")

            val body = "Content-Location: $mediaUrl\nStart-Position: $startSeconds\n"
            OutputStreamWriter(conn.outputStream).use { it.write(body) }
            conn.responseCode
            conn.disconnect()
        }

    override suspend fun pause() = withContext(Dispatchers.IO) {
        postCommand("/rate?value=0.000000")
    }

    override suspend fun resume() = withContext(Dispatchers.IO) {
        postCommand("/rate?value=1.000000")
    }

    override suspend fun stop() = withContext(Dispatchers.IO) {
        postCommand("/stop")
    }

    override suspend fun seek(seconds: Double) = withContext(Dispatchers.IO) {
        postCommand("/scrub?position=$seconds")
    }

    override suspend fun setVolume(volume: Double) = withContext(Dispatchers.IO) {
        postCommand("/volume?value=${volume.coerceIn(0.0, 1.0)}")
    }

    override suspend fun setSpeed(speed: Double) = withContext(Dispatchers.IO) {
        postCommand("/rate?value=$speed")
    }

    override fun disconnect() {
        // AirPlay is stateless HTTP; no persistent socket to close
    }

    private fun postCommand(path: String) {
        runCatching {
            val url = URL("$baseUrl$path")
            val conn = com.freedom.player.core.network.NetworkPrivacyHttp.openHttpConnection(url)
            conn.connectTimeout = 3000
            conn.readTimeout = 3000
            conn.requestMethod = "POST"
            conn.setRequestProperty("User-Agent", "MediaControl/1.0")
            conn.responseCode
            conn.disconnect()
        }
    }
}
