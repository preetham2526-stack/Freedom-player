package com.freedom.player.core.network.fcast

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class CastConnectionState { IDLE, CONNECTING, CASTING, ERROR }

/**
 * Top-level casting controller: discovers receivers (FCast, Chromecast, AirPlay),
 * spins up the local HTTP streaming server for the file being cast, and drives the active ICastClient.
 */
class FCastController(context: Context) {
    private val discovery = UnifiedCastDiscovery(context.applicationContext)
    private var mediaServer: LocalMediaServer? = null
    private var client: ICastClient? = null
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var statusJob: Job? = null

    var state: CastConnectionState = CastConnectionState.IDLE
        private set
    var activeDevice: CastDevice? = null
        private set
    val connectedDeviceName: String?
        get() = activeDevice?.name
    val connectedProtocol: CastProtocol?
        get() = activeDevice?.protocol
    var lastError: String? = null
        private set

    private val _playbackStatus = MutableStateFlow<CastPlaybackStatus?>(null)
    val playbackStatus: StateFlow<CastPlaybackStatus?> = _playbackStatus

    var currentFilePath: String? = null
        private set
    var currentVideoTitle: String? = null
        private set

    fun discoverDevices(): Flow<List<CastDevice>> {
        if (!com.freedom.player.core.network.NetworkPrivacyGate.isAllowed()) {
            return kotlinx.coroutines.flow.emptyFlow()
        }
        return discovery.discover()
    }

    suspend fun castFile(
        device: CastDevice,
        filePath: String,
        startPositionSeconds: Double,
        videoTitle: String? = null,
        subtitlePath: String? = null,
        autoDetectSubtitles: Boolean = true
    ) {
        com.freedom.player.core.network.NetworkPrivacyGate.assertAllowed("Casting")
        state = CastConnectionState.CONNECTING
        activeDevice = device
        currentFilePath = filePath
        currentVideoTitle = videoTitle ?: java.io.File(filePath).nameWithoutExtension
        runCatching {
            stopCastingInternal(clearDevice = false)

            // Auto-detect sibling subtitle file if none explicitly passed and auto-detect is enabled
            val effectiveSubPath = subtitlePath ?: if (autoDetectSubtitles) findSiblingSubtitle(filePath) else null
            val server = LocalMediaServer(filePath, effectiveSubPath)
            val port = server.start()
            mediaServer = server

            val ip = findLocalIpAddress() ?: error("Could not determine this phone's LAN IP address")
            val url = "http://$ip:$port/media"
            val subUrl = if (effectiveSubPath != null) "http://$ip:$port/subtitles" else null

            val newClient: ICastClient = when (device.protocol) {
                CastProtocol.FCAST -> FCastClient(device).apply {
                    onDisconnected = {
                        scope.launch {
                            stopCastingInternal(clearDevice = true)
                            lastError = "Cast receiver disconnected"
                        }
                    }
                }
                CastProtocol.CHROMECAST -> ChromeCastClient(device)
                CastProtocol.AIRPLAY -> AirPlayClient(device)
            }
            newClient.connect()
            newClient.play(url, guessContainer(filePath), startPositionSeconds, subtitleUrl = subUrl)
            client = newClient
            state = CastConnectionState.CASTING

            // Forward playback status from client
            statusJob?.cancel()
            statusJob = scope.launch {
                newClient.playbackStatus.collect { status ->
                    _playbackStatus.value = status
                }
            }
        }.onFailure {
            lastError = it.message
            state = CastConnectionState.ERROR
            activeDevice = null
            stopCastingInternal(clearDevice = true)
        }
    }

    suspend fun pause() = client?.pause()
    suspend fun resume() = client?.resume()
    suspend fun seek(seconds: Double) = client?.seek(seconds)
    suspend fun setVolume(volume: Double) = client?.setVolume(volume)
    suspend fun setSpeed(speed: Double) = client?.setSpeed(speed)

    suspend fun stopCasting() {
        stopCastingInternal(clearDevice = true)
    }

    fun release() {
        statusJob?.cancel()
        scope.cancel()
        client?.disconnect()
        client = null
        mediaServer?.stop()
        mediaServer = null
        _playbackStatus.value = null
        activeDevice = null
        currentFilePath = null
        currentVideoTitle = null
        state = CastConnectionState.IDLE
    }

    private suspend fun stopCastingInternal(clearDevice: Boolean) {
        statusJob?.cancel()
        client?.stop()
        client?.disconnect()
        client = null
        mediaServer?.stop()
        mediaServer = null
        _playbackStatus.value = null
        if (clearDevice) {
            activeDevice = null
            currentFilePath = null
            currentVideoTitle = null
            state = CastConnectionState.IDLE
        }
    }
}

private fun findSiblingSubtitle(videoPath: String): String? {
    return runCatching {
        val videoFile = java.io.File(videoPath)
        val parent = videoFile.parentFile ?: return null
        val baseName = videoFile.nameWithoutExtension
        val extensions = listOf("srt", "vtt", "sub")
        extensions.map { java.io.File(parent, "$baseName.$it") }.firstOrNull { it.exists() && it.isFile }?.absolutePath
    }.getOrNull()
}

private fun guessContainer(filePath: String): String = when (filePath.substringAfterLast('.', "").lowercase()) {
    "mp4", "m4v" -> "video/mp4"
    "mkv" -> "video/x-matroska"
    "webm" -> "video/webm"
    "avi" -> "video/x-msvideo"
    "mov" -> "video/quicktime"
    else -> "application/octet-stream"
}
