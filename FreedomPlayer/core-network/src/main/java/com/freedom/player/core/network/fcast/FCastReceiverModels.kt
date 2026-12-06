package com.freedom.player.core.network.fcast

import kotlinx.serialization.Serializable

/**
 * An incoming cast request sent by an FCast sender device.
 */
data class IncomingCastRequest(
    val id: String = java.util.UUID.randomUUID().toString(),
    val senderName: String,
    val senderIp: String,
    val mediaUrl: String,
    val videoTitle: String,
    val startPositionSeconds: Double = 0.0,
    val speed: Double = 1.0,
    val headers: Map<String, String> = emptyMap(),
    val timestampMs: Long = System.currentTimeMillis()
)

/**
 * Commands delivered from the FCast sender during an active casting session.
 */
sealed interface FCastReceiverCommand {
    data object Pause : FCastReceiverCommand
    data object Resume : FCastReceiverCommand
    data class Seek(val seconds: Double) : FCastReceiverCommand
    data class SetVolume(val volume: Double) : FCastReceiverCommand
    data class SetSpeed(val speed: Double) : FCastReceiverCommand
    data object Stop : FCastReceiverCommand
}

/**
 * High-level state of the FCast Receiver subsystem.
 */
enum class FCastReceiverState {
    OFFLINE_PRIVACY,
    IDLE,
    LISTENING,
    CONNECTED,
    PLAYING,
    ERROR
}

/**
 * Active casting session info.
 */
data class FCastReceiverSession(
    val sessionId: String = java.util.UUID.randomUUID().toString(),
    val senderName: String,
    val senderIp: String,
    val mediaUrl: String,
    val videoTitle: String,
    val startTimeSeconds: Double = 0.0
)
