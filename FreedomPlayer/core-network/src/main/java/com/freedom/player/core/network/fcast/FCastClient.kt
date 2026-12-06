package com.freedom.player.core.network.fcast

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.DataOutputStream
import java.net.InetSocketAddress
import java.net.Socket

/**
 * A live connection to one FCast receiver. Opens a plain TCP socket on the receiver's
 * advertised port (normally 46899) and writes framed protocol packets — see
 * FCastProtocol.kt for the wire format.
 *
 * Also runs a background read loop: the protocol is bidirectional (Ping/Pong keep the
 * connection alive, PlaybackUpdate reports the receiver's real playback state) — a
 * write-only client will get dropped by receivers that expect a Pong reply to their
 * Ping. [onPlaybackUpdateJson] gets the raw JSON body of PlaybackUpdate packets:
 * exposed as raw text rather than a strict typed schema since the exact
 * PlaybackUpdateMessage field set isn't confirmed against the live protocol docs.
 */
class FCastClient(override val device: CastDevice) : ICastClient {
    private var socket: Socket? = null
    private var out: DataOutputStream? = null
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jsonParser = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }

    private val _playbackStatus = kotlinx.coroutines.flow.MutableStateFlow<CastPlaybackStatus?>(null)
    override val playbackStatus: kotlinx.coroutines.flow.StateFlow<CastPlaybackStatus?> = _playbackStatus

    var onPlaybackUpdateJson: ((String) -> Unit)? = null
    var onDisconnected: (() -> Unit)? = null
    @Volatile
    private var userDisconnected = false

    override suspend fun connect() = withContext(Dispatchers.IO) {
        com.freedom.player.core.network.NetworkPrivacyGate.assertAllowed("FCast connection")
        userDisconnected = false
        val s = Socket()
        try {
            s.connect(InetSocketAddress(device.host, device.port), 5000)
            s.soTimeout = 5000
            val outStream = DataOutputStream(s.getOutputStream())
            // Verify remote is a live FCast receiver via VERSION handshake
            writeFCastPacket(outStream, FCastOpcode.VERSION, "{\"version\": 2}")
            val ack = readFCastPacket(s.getInputStream())
                ?: throw IllegalStateException("FCast receiver closed connection during handshake")
            if (ack.first != FCastOpcode.VERSION && ack.first != FCastOpcode.PONG && ack.first != FCastOpcode.PLAYBACK_UPDATE) {
                throw IllegalStateException("Unexpected FCast handshake opcode: ${ack.first}")
            }
            s.soTimeout = 0
            socket = s
            out = outStream
            startReadLoop(s)
        } catch (e: Exception) {
            runCatching { s.close() }
            throw e
        }
    }

    private fun startReadLoop(s: Socket) {
        ioScope.launch {
            val input = s.getInputStream()
            while (!s.isClosed) {
                val packet = runCatching { readFCastPacket(input) }.getOrNull() ?: break
                val (opcode, body) = packet
                when (opcode) {
                    FCastOpcode.PING -> out?.let { runCatching { writeFCastPacket(it, FCastOpcode.PONG) } }
                    FCastOpcode.PLAYBACK_UPDATE -> {
                        val jsonStr = String(body, Charsets.UTF_8)
                        onPlaybackUpdateJson?.invoke(jsonStr)
                        runCatching {
                            val update = jsonParser.decodeFromString<FCastPlaybackUpdate>(jsonStr)
                            val isPlaying = when (update.state) {
                                1, 3 -> true
                                2 -> false
                                else -> _playbackStatus.value?.isPlaying ?: true
                            }
                            _playbackStatus.value = CastPlaybackStatus(
                                timeSeconds = update.time ?: _playbackStatus.value?.timeSeconds ?: 0.0,
                                durationSeconds = update.duration ?: _playbackStatus.value?.durationSeconds ?: 0.0,
                                isPlaying = isPlaying
                            )
                        }
                    }
                }
            }
            if (!userDisconnected) {
                runCatching { s.close() }
                socket = null
                out = null
                onDisconnected?.invoke()
            }
        }
    }

    override suspend fun play(mediaUrl: String, container: String, startSeconds: Double, speed: Double, subtitleUrl: String?) =
        withContext(Dispatchers.IO) {
            _playbackStatus.value = CastPlaybackStatus(timeSeconds = startSeconds, durationSeconds = 0.0, isPlaying = true)
            out?.let { writePlay(it, PlayMessage(container = container, url = mediaUrl, time = startSeconds, speed = speed)) }
            Unit
        }

    override suspend fun pause() = withContext(Dispatchers.IO) {
        _playbackStatus.value = _playbackStatus.value?.copy(isPlaying = false)
        out?.let { writePause(it) }
        Unit
    }

    override suspend fun resume() = withContext(Dispatchers.IO) {
        _playbackStatus.value = _playbackStatus.value?.copy(isPlaying = true)
        out?.let { writeResume(it) }
        Unit
    }

    override suspend fun stop() = withContext(Dispatchers.IO) { out?.let { writeStop(it) }; Unit }
    override suspend fun seek(seconds: Double) = withContext(Dispatchers.IO) {
        _playbackStatus.value = _playbackStatus.value?.copy(timeSeconds = seconds)
        out?.let { writeSeek(it, seconds) }
        Unit
    }
    override suspend fun setVolume(volume: Double) = withContext(Dispatchers.IO) { out?.let { writeSetVolume(it, volume) }; Unit }
    override suspend fun setSpeed(speed: Double) = withContext(Dispatchers.IO) { out?.let { writeSetSpeed(it, speed) }; Unit }

    override fun disconnect() {
        userDisconnected = true
        ioScope.cancel()
        runCatching { socket?.close() }
        socket = null
        out = null
    }
}
