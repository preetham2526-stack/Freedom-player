package com.freedom.player.core.network.fcast

enum class CastProtocol(val label: String, val defaultPort: Int) {
    FCAST("FCast", FCAST_DEFAULT_PORT),
    CHROMECAST("Chromecast", 8009),
    AIRPLAY("AirPlay", 7000)
}

data class CastDevice(
    val name: String,
    val host: String,
    val port: Int,
    val protocol: CastProtocol
)

data class CastPlaybackStatus(
    val timeSeconds: Double,
    val durationSeconds: Double,
    val isPlaying: Boolean
)

interface ICastClient {
    val device: CastDevice
    val playbackStatus: kotlinx.coroutines.flow.StateFlow<CastPlaybackStatus?>
    suspend fun connect()
    suspend fun play(mediaUrl: String, container: String, startSeconds: Double = 0.0, speed: Double = 1.0, subtitleUrl: String? = null)
    suspend fun pause()
    suspend fun resume()
    suspend fun stop()
    suspend fun seek(seconds: Double)
    suspend fun setVolume(volume: Double)
    suspend fun setSpeed(speed: Double)
    fun disconnect()
}
