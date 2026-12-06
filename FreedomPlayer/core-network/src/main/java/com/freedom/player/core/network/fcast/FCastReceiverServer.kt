package com.freedom.player.core.network.fcast

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.DataOutputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URI

private const val TAG = "FCastReceiverServer"

/**
 * Low-level TCP Server for receiving FCast connections and playback commands.
 * Adheres to the FCast v2 protocol specification (port 46899).
 */
class FCastReceiverServer(
    val requestedPort: Int = FCAST_DEFAULT_PORT,
    private val onIncomingPlay: (IncomingCastRequest) -> Unit,
    private val onCommand: (FCastReceiverCommand) -> Unit,
    private val onClientDisconnected: () -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jsonParser = Json { ignoreUnknownKeys = true; isLenient = true; encodeDefaults = false }

    private var serverSocket: ServerSocket? = null
    private var activeClient: Socket? = null
    private var activeOut: DataOutputStream? = null

    var actualPort: Int = 0
        private set
    var isRunning: Boolean = false
        private set

    @Synchronized
    fun start(): Int {
        if (isRunning) return actualPort

        // Verify Privacy Mode
        com.freedom.player.core.network.NetworkPrivacyGate.assertAllowed("FCast Receiver Server")

        val socket = runCatching {
            ServerSocket().apply {
                reuseAddress = true
                bind(InetSocketAddress(requestedPort))
            }
        }.recoverCatching {
            Log.w(TAG, "Port $requestedPort occupied; falling back to ephemeral port")
            ServerSocket().apply {
                reuseAddress = true
                bind(InetSocketAddress(0))
            }
        }.getOrThrow()

        serverSocket = socket
        actualPort = socket.localPort
        isRunning = true
        Log.i(TAG, "FCast Receiver listening on port $actualPort")

        scope.launch {
            acceptLoop(socket)
        }
        return actualPort
    }

    private suspend fun acceptLoop(server: ServerSocket) = withContext(Dispatchers.IO) {
        while (isRunning && !server.isClosed && isActive) {
            try {
                val client = server.accept()
                Log.i(TAG, "Incoming client connected from: ${client.inetAddress.hostAddress}")

                // Drop previous client if connected (single active sender session)
                synchronized(this@FCastReceiverServer) {
                    closeActiveClient()
                    activeClient = client
                    activeOut = DataOutputStream(client.getOutputStream())
                }

                // Dedicated read loop coroutine so acceptLoop remains non-blocking for subsequent or reconnecting clients
                scope.launch {
                    val out = synchronized(this@FCastReceiverServer) { activeOut }
                    if (out != null) {
                        handleClientReadLoop(client, out)
                    }
                }
            } catch (e: Exception) {
                if (isRunning && !server.isClosed) {
                    Log.w(TAG, "Exception in accept loop: ${e.message}")
                }
            }
        }
    }

    private suspend fun handleClientReadLoop(client: Socket, out: DataOutputStream) = withContext(Dispatchers.IO) {
        val input = client.getInputStream()
        try {
            while (isRunning && !client.isClosed && isActive) {
                val packet = runCatching { readFCastPacket(input) }.getOrNull() ?: break
                val (opcode, body) = packet

                when (opcode) {
                    FCastOpcode.PING -> {
                        runCatching { writeFCastPacket(out, FCastOpcode.PONG) }
                    }
                    FCastOpcode.VERSION -> {
                        runCatching {
                            writeFCastPacket(out, FCastOpcode.VERSION, "{\"version\": 2}")
                        }
                    }
                    FCastOpcode.PLAY -> {
                        val jsonStr = String(body, Charsets.UTF_8)
                        Log.i(TAG, "Received PLAY packet: $jsonStr")
                        val playMsg = runCatching { jsonParser.decodeFromString<PlayMessage>(jsonStr) }.getOrNull()
                        if (playMsg != null && (!playMsg.url.isNullOrBlank() || !playMsg.content.isNullOrBlank())) {
                            val streamUrl = playMsg.url ?: playMsg.content ?: ""
                            val senderIp = client.inetAddress.hostAddress ?: "Unknown"
                            val senderName = playMsg.headers?.get("User-Agent")
                                ?: playMsg.headers?.get("X-Sender-Name")
                                ?: "Device ($senderIp)"
                            val videoTitle = extractTitleFromUrl(streamUrl)

                            val request = IncomingCastRequest(
                                senderName = senderName,
                                senderIp = senderIp,
                                mediaUrl = streamUrl,
                                videoTitle = videoTitle,
                                startPositionSeconds = playMsg.time ?: 0.0,
                                speed = playMsg.speed ?: 1.0,
                                headers = playMsg.headers ?: emptyMap()
                            )
                            onIncomingPlay(request)
                        }
                    }
                    FCastOpcode.PAUSE -> {
                        Log.i(TAG, "Received PAUSE packet")
                        onCommand(FCastReceiverCommand.Pause)
                    }
                    FCastOpcode.RESUME -> {
                        Log.i(TAG, "Received RESUME packet")
                        onCommand(FCastReceiverCommand.Resume)
                    }
                    FCastOpcode.SEEK -> {
                        val jsonStr = String(body, Charsets.UTF_8)
                        val seekMsg = runCatching { jsonParser.decodeFromString<SeekMessage>(jsonStr) }.getOrNull()
                        if (seekMsg != null) {
                            Log.i(TAG, "Received SEEK to: ${seekMsg.time}s")
                            onCommand(FCastReceiverCommand.Seek(seekMsg.time))
                        }
                    }
                    FCastOpcode.SET_VOLUME -> {
                        val jsonStr = String(body, Charsets.UTF_8)
                        val volMsg = runCatching { jsonParser.decodeFromString<SetVolumeMessage>(jsonStr) }.getOrNull()
                        if (volMsg != null) {
                            Log.i(TAG, "Received SET_VOLUME: ${volMsg.volume}")
                            onCommand(FCastReceiverCommand.SetVolume(volMsg.volume))
                        }
                    }
                    FCastOpcode.SET_SPEED -> {
                        val jsonStr = String(body, Charsets.UTF_8)
                        val spdMsg = runCatching { jsonParser.decodeFromString<SetSpeedMessage>(jsonStr) }.getOrNull()
                        if (spdMsg != null) {
                            Log.i(TAG, "Received SET_SPEED: ${spdMsg.speed}")
                            onCommand(FCastReceiverCommand.SetSpeed(spdMsg.speed))
                        }
                    }
                    FCastOpcode.STOP -> {
                        Log.i(TAG, "Received STOP packet")
                        onCommand(FCastReceiverCommand.Stop)
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Client read loop terminated: ${e.message}")
        } finally {
            val wasActive = synchronized(this@FCastReceiverServer) {
                if (activeClient == client) {
                    closeActiveClient()
                    true
                } else {
                    runCatching { client.close() }
                    false
                }
            }
            if (wasActive) {
                onClientDisconnected()
            }
        }
    }

    fun sendPlaybackUpdate(timeSeconds: Double, durationSeconds: Double, isPlaying: Boolean, speed: Double = 1.0) {
        val out = activeOut ?: return
        scope.launch {
            runCatching {
                val stateInt = if (isPlaying) 1 else 2
                val update = FCastPlaybackUpdate(
                    time = timeSeconds,
                    duration = durationSeconds,
                    state = stateInt,
                    speed = speed
                )
                val bodyJson = jsonParser.encodeToString(update)
                writeFCastPacket(out, FCastOpcode.PLAYBACK_UPDATE, bodyJson)
            }.onFailure {
                Log.w(TAG, "Failed to send PlaybackUpdate: ${it.message}")
            }
        }
    }

    fun sendStop() {
        val out = activeOut ?: return
        scope.launch {
            runCatching {
                writeStop(out)
            }
        }
    }

    @Synchronized
    private fun closeActiveClient() {
        runCatching { activeOut?.flush() }
        runCatching { activeClient?.close() }
        activeClient = null
        activeOut = null
    }

    @Synchronized
    fun stop() {
        isRunning = false
        closeActiveClient()
        runCatching { serverSocket?.close() }
        serverSocket = null
        scope.cancel()
        Log.i(TAG, "FCast Receiver server stopped")
    }

    private fun extractTitleFromUrl(url: String): String {
        return runCatching {
            val uri = URI(url)
            val path = uri.path
            val rawName = path.substringAfterLast('/')
            val decoded = java.net.URLDecoder.decode(rawName, "UTF-8")
            if (decoded.isNotBlank()) decoded.substringBeforeLast('.') else "Cast Stream"
        }.getOrDefault("Cast Stream")
    }
}
