package com.freedom.player.core.network.fcast

import android.content.Context
import android.os.Build
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private const val TAG = "FCastReceiverManager"

/**
 * Singleton orchestrator for the FCast Receiver subsystem in FreedomPlayer.
 * Coordinates discovery (mDNS), TCP socket server, active cast sessions, and QR pairing generation.
 */
class FCastReceiverManager private constructor(private val appContext: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }

    private val discoveryDelegate = lazy { FCastReceiverDiscovery(appContext) }
    private val discovery: FCastReceiverDiscovery by discoveryDelegate
    private var server: FCastReceiverServer? = null

    private val _state = MutableStateFlow(FCastReceiverState.IDLE)
    val state: StateFlow<FCastReceiverState> = _state.asStateFlow()

    private val _incomingRequest = MutableStateFlow<IncomingCastRequest?>(null)
    val incomingRequest: StateFlow<IncomingCastRequest?> = _incomingRequest.asStateFlow()

    private val _activeSession = MutableStateFlow<FCastReceiverSession?>(null)
    val activeSession: StateFlow<FCastReceiverSession?> = _activeSession.asStateFlow()

    private val _isHubVisible = MutableStateFlow(false)
    val isHubVisible: StateFlow<Boolean> = _isHubVisible.asStateFlow()

    fun setHubVisible(visible: Boolean) {
        _isHubVisible.value = visible
    }

    private val _commands = MutableSharedFlow<FCastReceiverCommand>(extraBufferCapacity = 16)
    val commands: SharedFlow<FCastReceiverCommand> = _commands.asSharedFlow()

    var listeningPort: Int = FCAST_DEFAULT_PORT
        private set
    var deviceDisplayName: String = "FreedomPlayer (${Build.MODEL})"
        private set

    fun setCustomDeviceName(name: String) {
        val clean = name.trim()
        deviceDisplayName = if (clean.isNotBlank()) clean else "FreedomPlayer (${Build.MODEL})"
        if (isListening) {
            discovery.unregisterService()
            discovery.registerService(deviceDisplayName, listeningPort)
        }
    }

    val isListening: Boolean
        get() = server?.isRunning == true

    @Synchronized
    fun startListening(customName: String? = null) {
        if (!com.freedom.player.core.network.NetworkPrivacyGate.isAllowed()) {
            Log.w(TAG, "Privacy Mode active: FCast Receiver refused to start")
            _state.value = FCastReceiverState.OFFLINE_PRIVACY
            return
        }

        if (server?.isRunning == true) {
            Log.d(TAG, "FCast Receiver already running on port $listeningPort")
            return
        }

        if (!customName.isNullOrBlank()) {
            deviceDisplayName = customName
        }

        runCatching {
            val receiverServer = FCastReceiverServer(
                requestedPort = FCAST_DEFAULT_PORT,
                onIncomingPlay = { request ->
                    Log.i(TAG, "Dispatched incoming cast request from ${request.senderName}")
                    _incomingRequest.value = request
                    _state.value = FCastReceiverState.CONNECTED
                },
                onCommand = { cmd ->
                    Log.d(TAG, "Forwarding remote command: $cmd")
                    scope.launch { _commands.emit(cmd) }
                },
                onClientDisconnected = {
                    Log.i(TAG, "Client socket closed; keeping active playback session resilient")
                    // Do NOT kill the active playback session if user is watching the stream on FreedomPlayer.
                    // Session is only ended on explicit Stop command, user disconnect, or user returning to browser.
                    _incomingRequest.value = null
                    _state.value = if (server?.isRunning == true) {
                        if (_activeSession.value != null) FCastReceiverState.PLAYING else FCastReceiverState.LISTENING
                    } else {
                        FCastReceiverState.IDLE
                    }
                }
            )

            val port = receiverServer.start()
            server = receiverServer
            listeningPort = port

            // Register via mDNS
            discovery.registerService(deviceDisplayName, port)
            _state.value = FCastReceiverState.LISTENING
            Log.i(TAG, "FCast Receiver active on port $port with name '$deviceDisplayName'")
        }.onFailure {
            Log.e(TAG, "Failed to start FCast Receiver", it)
            _state.value = FCastReceiverState.ERROR
            stopListening()
        }
    }

    @Synchronized
    fun stopListening() {
        val wasActive = server != null || _incomingRequest.value != null || _activeSession.value != null
        if (discoveryDelegate.isInitialized()) {
            discovery.unregisterService()
        }
        server?.stop()
        server = null
        _incomingRequest.value = null
        _activeSession.value = null
        _state.value = if (!com.freedom.player.core.network.NetworkPrivacyGate.isAllowed()) {
            FCastReceiverState.OFFLINE_PRIVACY
        } else {
            FCastReceiverState.IDLE
        }
        if (wasActive) {
            Log.i(TAG, "FCast Receiver stopped")
        }
    }

    /**
     * User accepted the incoming cast request.
     */
    fun acceptCast(request: IncomingCastRequest): FCastReceiverSession {
        val session = FCastReceiverSession(
            sessionId = request.id,
            senderName = request.senderName,
            senderIp = request.senderIp,
            mediaUrl = request.mediaUrl,
            videoTitle = request.videoTitle,
            startTimeSeconds = request.startPositionSeconds
        )
        _activeSession.value = session
        _incomingRequest.value = null
        _state.value = FCastReceiverState.PLAYING
        Log.i(TAG, "Cast accepted: playing ${session.videoTitle}")
        return session
    }

    /**
     * User declined the incoming cast request.
     */
    fun declineCast(request: IncomingCastRequest) {
        if (_incomingRequest.value?.id == request.id) {
            _incomingRequest.value = null
            server?.sendStop()
            _state.value = if (isListening) FCastReceiverState.LISTENING else FCastReceiverState.IDLE
            Log.i(TAG, "Cast request declined from ${request.senderName}")
        }
    }

    /**
     * Conclude the active playback session.
     */
    fun endActiveSession() {
        if (_activeSession.value != null) {
            server?.sendStop()
            _activeSession.value = null
            _state.value = if (isListening) FCastReceiverState.LISTENING else FCastReceiverState.IDLE
            Log.i(TAG, "Active cast session ended")
        }
    }

    /**
     * Push player status updates back to the connected sender.
     */
    fun sendPlaybackStatus(timeSeconds: Double, durationSeconds: Double, isPlaying: Boolean, speed: Double = 1.0) {
        server?.sendPlaybackUpdate(timeSeconds, durationSeconds, isPlaying, speed)
    }

    /**
     * Returns the official FCast QR pairing payload:
     * fcast://r/<base64url> of { "name": "...", "addresses": ["..."], "services": [{"port": 46899, "type": 0}] }
     */
    fun getQrPayloadString(): String {
        val ip = findLocalIpAddress() ?: "127.0.0.1"
        val config = FCastQrNetworkConfig(
            name = deviceDisplayName,
            addresses = listOf(ip),
            services = listOf(FCastQrService(port = listeningPort, type = 0))
        )
        val jsonStr = json.encodeToString(config)
        val b64 = Base64.encodeToString(
            jsonStr.toByteArray(Charsets.UTF_8),
            Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP
        )
        return "fcast://r/$b64"
    }

    companion object {
        @Volatile
        private var instance: FCastReceiverManager? = null

        fun getInstance(context: Context): FCastReceiverManager {
            return instance ?: synchronized(this) {
                instance ?: FCastReceiverManager(context.applicationContext).also { instance = it }
            }
        }
    }
}
