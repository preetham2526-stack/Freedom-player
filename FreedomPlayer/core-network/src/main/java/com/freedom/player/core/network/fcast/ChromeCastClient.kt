package com.freedom.player.core.network.fcast

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.concurrent.atomic.AtomicInteger
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

/**
 * Native Google Cast V2 client using TLS on port 8009.
 * Communicates with Chromecast, Google TV, Android TV, and Nest Hub displays.
 */
class ChromeCastClient(override val device: CastDevice) : ICastClient {

    private var socket: SSLSocket? = null
    private var out: DataOutputStream? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val requestId = AtomicInteger(1)

    private var destinationId = "receiver-0"
    private var sessionId: String? = null
    private var mediaSessionId: Long? = null
    private val transportIdDeferred = kotlinx.coroutines.CompletableDeferred<String>()

    private val _playbackStatus = kotlinx.coroutines.flow.MutableStateFlow<CastPlaybackStatus?>(null)
    override val playbackStatus: kotlinx.coroutines.flow.StateFlow<CastPlaybackStatus?> = _playbackStatus

    override suspend fun connect() = withContext(Dispatchers.IO) {
        val trustAll = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
            override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
        }
        val sslContext = SSLContext.getInstance("TLS")
        sslContext.init(null, arrayOf<TrustManager>(trustAll), SecureRandom())

        com.freedom.player.core.network.NetworkPrivacyGate.assertAllowed("ChromeCast connection")
        val s = sslContext.socketFactory.createSocket(device.host, device.port) as SSLSocket
        s.soTimeout = 0
        s.startHandshake()
        socket = s
        out = DataOutputStream(s.getOutputStream())

        // 1. Send CONNECT to receiver-0
        sendMessage("urn:x-cast:com.google.cast.tp.connection", "receiver-0", """{"type":"CONNECT"}""")

        // 2. Launch Default Media Receiver app (CC1AD845)
        val req = requestId.getAndIncrement()
        sendMessage(
            "urn:x-cast:com.google.cast.receiver",
            "receiver-0",
            """{"type":"LAUNCH","appId":"CC1AD845","requestId":$req}"""
        )

        // Start background reader and heartbeat loop
        startReadLoop(s)
        startHeartbeatLoop()
    }

    private fun startHeartbeatLoop() {
        scope.launch {
            while (socket?.isConnected == true && !socket!!.isClosed) {
                kotlinx.coroutines.delay(5000)
                sendMessage("urn:x-cast:com.google.cast.tp.heartbeat", "receiver-0", """{"type":"PING"}""")
            }
        }
    }

    private fun startReadLoop(s: SSLSocket) {
        scope.launch {
            val input = DataInputStream(s.getInputStream())
            while (!s.isClosed) {
                val len = runCatching { input.readInt() }.getOrNull() ?: break
                if (len <= 0 || len > 1024 * 1024) break
                val bytes = ByteArray(len)
                runCatching { input.readFully(bytes) }.getOrNull() ?: break

                // Parse JSON payload from CastMessage
                val payload = extractPayload(bytes) ?: continue
                handleIncomingJson(payload)
            }
        }
    }

    private fun handleIncomingJson(json: String) {
        // Respond to heartbeat PING immediately
        if (json.contains(""""type":"PING"""", ignoreCase = true) || json.contains("PING")) {
            sendMessage("urn:x-cast:com.google.cast.tp.heartbeat", "receiver-0", """{"type":"PONG"}""")
        }

        // Look for transportId to connect to the media receiver app
        if (json.contains("transportId", ignoreCase = true)) {
            val tId = json.substringAfter(""""transportId":"""").substringBefore('"')
            if (tId.isNotEmpty()) {
                destinationId = tId
                // Connect to the launched media receiver app
                sendMessage("urn:x-cast:com.google.cast.tp.connection", destinationId, """{"type":"CONNECT"}""")
                if (!transportIdDeferred.isCompleted) {
                    transportIdDeferred.complete(tId)
                }
            }
        }
        if (json.contains("sessionId", ignoreCase = true)) {
            val sId = json.substringAfter(""""sessionId":"""").substringBefore('"')
            if (sId.isNotEmpty()) sessionId = sId
        }
        if (json.contains("mediaSessionId", ignoreCase = true)) {
            val mId = json.substringAfter(""""mediaSessionId":""").substringBefore(',').substringBefore('}').trim().toLongOrNull()
            if (mId != null) mediaSessionId = mId
        }

        // Parse MEDIA_STATUS updates to keep playback position & state in sync
        if (json.contains("MEDIA_STATUS", ignoreCase = true) || json.contains("playerState", ignoreCase = true)) {
            val timeSec = if (json.contains("currentTime")) {
                json.substringAfter(""""currentTime":""").substringBefore(',').substringBefore('}').trim().toDoubleOrNull()
            } else null

            val durSec = if (json.contains("duration")) {
                json.substringAfter(""""duration":""").substringBefore(',').substringBefore('}').trim().toDoubleOrNull()
            } else null

            val isPlaying = if (json.contains("playerState")) {
                val pState = json.substringAfter(""""playerState":"""").substringBefore('"').uppercase()
                pState == "PLAYING" || pState == "BUFFERING"
            } else _playbackStatus.value?.isPlaying ?: true

            if (timeSec != null || durSec != null) {
                _playbackStatus.value = CastPlaybackStatus(
                    timeSeconds = timeSec ?: _playbackStatus.value?.timeSeconds ?: 0.0,
                    durationSeconds = durSec ?: _playbackStatus.value?.durationSeconds ?: 0.0,
                    isPlaying = isPlaying
                )
            }
        }
    }

    override suspend fun play(mediaUrl: String, container: String, startSeconds: Double, speed: Double, subtitleUrl: String?) =
        withContext(Dispatchers.IO) {
            // Await app launch and transportId connection (up to 8 seconds for Android TV)
            if (!transportIdDeferred.isCompleted) {
                kotlinx.coroutines.withTimeoutOrNull(8000) { transportIdDeferred.await() }
            }

            _playbackStatus.value = CastPlaybackStatus(timeSeconds = startSeconds, durationSeconds = 0.0, isPlaying = true)
            val req = requestId.getAndIncrement()

            val tracksBlock = if (!subtitleUrl.isNullOrBlank()) {
                """,
                "tracks": [{
                    "trackId": 1,
                    "type": "TEXT",
                    "trackContentType": "text/vtt",
                    "contentId": "$subtitleUrl",
                    "name": "Subtitles",
                    "language": "en"
                }],
                "activeTrackIds": [1]"""
            } else ""

            val loadJson = """
                {
                    "type": "LOAD",
                    "requestId": $req,
                    "autoplay": true,
                    "currentTime": $startSeconds,
                    "playbackRate": $speed,
                    "media": {
                        "contentId": "$mediaUrl",
                        "streamType": "BUFFERED",
                        "contentType": "$container"$tracksBlock
                    }
                }
            """.trimIndent()
            sendMessage("urn:x-cast:com.google.cast.media", destinationId, loadJson)
        }

    override suspend fun pause() = withContext(Dispatchers.IO) {
        _playbackStatus.value = _playbackStatus.value?.copy(isPlaying = false)
        val req = requestId.getAndIncrement()
        val mId = mediaSessionId ?: 1L
        sendMessage("urn:x-cast:com.google.cast.media", destinationId, """{"type":"PAUSE","requestId":$req,"mediaSessionId":$mId}""")
    }

    override suspend fun resume() = withContext(Dispatchers.IO) {
        _playbackStatus.value = _playbackStatus.value?.copy(isPlaying = true)
        val req = requestId.getAndIncrement()
        val mId = mediaSessionId ?: 1L
        sendMessage("urn:x-cast:com.google.cast.media", destinationId, """{"type":"PLAY","requestId":$req,"mediaSessionId":$mId}""")
    }

    override suspend fun stop() = withContext(Dispatchers.IO) {
        val req = requestId.getAndIncrement()
        val mId = mediaSessionId ?: 1L
        sendMessage("urn:x-cast:com.google.cast.media", destinationId, """{"type":"STOP","requestId":$req,"mediaSessionId":$mId}""")
    }

    override suspend fun seek(seconds: Double) = withContext(Dispatchers.IO) {
        _playbackStatus.value = _playbackStatus.value?.copy(timeSeconds = seconds)
        val req = requestId.getAndIncrement()
        val mId = mediaSessionId ?: 1L
        sendMessage("urn:x-cast:com.google.cast.media", destinationId, """{"type":"SEEK","requestId":$req,"mediaSessionId":$mId,"currentTime":$seconds}""")
    }

    override suspend fun setVolume(volume: Double) = withContext(Dispatchers.IO) {
        val req = requestId.getAndIncrement()
        val vol = volume.coerceIn(0.0, 1.0)
        sendMessage("urn:x-cast:com.google.cast.receiver", "receiver-0", """{"type":"SET_VOLUME","requestId":$req,"volume":{"level":$vol}}""")
    }

    override suspend fun setSpeed(speed: Double) = withContext(Dispatchers.IO) {
        // Handled in play or setPlaybackRate
    }

    override fun disconnect() {
        scope.cancel()
        runCatching {
            sendMessage("urn:x-cast:com.google.cast.tp.connection", destinationId, """{"type":"CLOSE"}""")
            socket?.close()
        }
        socket = null
        out = null
    }

    private fun sendMessage(namespace: String, dest: String, jsonPayload: String) {
        val stream = out ?: return
        runCatching {
            val encoded = encodeCastMessage(
                sourceId = "sender-0",
                destId = dest,
                namespace = namespace,
                payload = jsonPayload
            )
            synchronized(stream) {
                stream.writeInt(encoded.size)
                stream.write(encoded)
                stream.flush()
            }
        }
    }

    companion object {
        /** Encodes a CastMessage protobuf without external dependencies */
        fun encodeCastMessage(sourceId: String, destId: String, namespace: String, payload: String): ByteArray {
            val baos = ByteArrayOutputStream()
            // Field 1: protocol_version = 0 (varint)
            baos.write(0x08)
            baos.write(0x00)
            // Field 2: source_id (string)
            writeStringField(baos, 2, sourceId)
            // Field 3: destination_id (string)
            writeStringField(baos, 3, destId)
            // Field 4: namespace (string)
            writeStringField(baos, 4, namespace)
            // Field 5: payload_type = 0 (STRING)
            baos.write(0x28)
            baos.write(0x00)
            // Field 6: payload_utf8 (string)
            writeStringField(baos, 6, payload)
            return baos.toByteArray()
        }

        private fun writeStringField(baos: ByteArrayOutputStream, fieldNumber: Int, value: String) {
            val tag = (fieldNumber shl 3) or 2
            baos.write(tag)
            val bytes = value.toByteArray(Charsets.UTF_8)
            writeVarint(baos, bytes.size)
            baos.write(bytes)
        }

        private fun writeVarint(baos: ByteArrayOutputStream, value: Int) {
            var v = value
            while (v and 0x7F.inv() != 0) {
                baos.write((v and 0x7F) or 0x80)
                v = v ushr 7
            }
            baos.write(v and 0x7F)
        }

        private fun extractPayload(bytes: ByteArray): String? {
            // Find Field 6 (tag 0x32) in raw protobuf
            var i = 0
            while (i < bytes.size) {
                val tag = bytes[i].toInt() and 0xFF
                i++
                val wire = tag and 0x07
                val field = tag ushr 3
                if (wire == 2) { // length delimited
                    var len = 0
                    var shift = 0
                    while (i < bytes.size) {
                        val b = bytes[i].toInt() and 0xFF
                        i++
                        len = len or ((b and 0x7F) shl shift)
                        if (b and 0x80 == 0) break
                        shift += 7
                    }
                    if (field == 6 && i + len <= bytes.size) {
                        return String(bytes, i, len, Charsets.UTF_8)
                    }
                    i += len
                } else if (wire == 0) { // varint
                    while (i < bytes.size && (bytes[i].toInt() and 0x80) != 0) i++
                    i++
                } else {
                    break
                }
            }
            return null
        }
    }
}
