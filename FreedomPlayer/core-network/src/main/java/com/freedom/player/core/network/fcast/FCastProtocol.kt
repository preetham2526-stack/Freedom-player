package com.freedom.player.core.network.fcast

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.DataOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * FCast wire protocol (https://docs.fcast.org/protocol/v2/): TCP port 46899, each packet
 * is a 4-byte little-endian uint32 "size" (total size INCLUDING the opcode byte) followed
 * by the opcode byte, followed by an optional UTF-8 JSON body. Receivers are found via
 * mDNS under the service type "_fcast._tcp." (see FCastDiscovery.kt).
 */
object FCastOpcode {
    const val PLAY = 1
    const val PAUSE = 2
    const val RESUME = 3
    const val STOP = 4
    const val SEEK = 5
    const val PLAYBACK_UPDATE = 6
    const val SET_VOLUME = 8
    const val SET_SPEED = 10
    const val VERSION = 11
    const val PING = 12
    const val PONG = 13
}

const val FCAST_DEFAULT_PORT = 46899
const val FCAST_SERVICE_TYPE = "_fcast._tcp"

private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }

@Serializable
data class PlayMessage(
    val container: String,
    val url: String? = null,
    val content: String? = null,
    val time: Double? = null,
    val speed: Double? = null,
    val headers: Map<String, String>? = null
)

@Serializable
data class SeekMessage(val time: Double)

@Serializable
data class SetVolumeMessage(val volume: Double)

@Serializable
data class SetSpeedMessage(val speed: Double)

@Serializable
data class FCastPlaybackUpdate(
    val time: Double? = null,
    val duration: Double? = null,
    val state: Int? = null,
    val speed: Double? = null
)

fun writeFCastPacket(out: DataOutputStream, opcode: Int, body: String? = null) {
    val bodyBytes = body?.toByteArray(Charsets.UTF_8)
    val size = 1 + (bodyBytes?.size ?: 0)
    val header = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(size).array()
    out.write(header)
    out.write(opcode)
    if (bodyBytes != null) out.write(bodyBytes)
    out.flush()
}

fun writePlay(out: DataOutputStream, message: PlayMessage) =
    writeFCastPacket(out, FCastOpcode.PLAY, json.encodeToString(message))

fun writePause(out: DataOutputStream) = writeFCastPacket(out, FCastOpcode.PAUSE)
fun writeResume(out: DataOutputStream) = writeFCastPacket(out, FCastOpcode.RESUME)
fun writeStop(out: DataOutputStream) = writeFCastPacket(out, FCastOpcode.STOP)
fun writeSeek(out: DataOutputStream, seconds: Double) =
    writeFCastPacket(out, FCastOpcode.SEEK, json.encodeToString(SeekMessage(seconds)))
fun writeSetVolume(out: DataOutputStream, volume: Double) =
    writeFCastPacket(out, FCastOpcode.SET_VOLUME, json.encodeToString(SetVolumeMessage(volume)))
fun writeSetSpeed(out: DataOutputStream, speed: Double) =
    writeFCastPacket(out, FCastOpcode.SET_SPEED, json.encodeToString(SetSpeedMessage(speed)))
fun writePing(out: DataOutputStream) = writeFCastPacket(out, FCastOpcode.PING)

/** Blocking read of one packet; returns opcode to body-bytes. Caller runs this on a background thread/loop. */
fun readFCastPacket(input: InputStream): Pair<Int, ByteArray>? {
    val sizeBytes = input.readNBytesCompat(4) ?: return null
    val size = ByteBuffer.wrap(sizeBytes).order(ByteOrder.LITTLE_ENDIAN).int
    if (size <= 0) return null
    val rest = input.readNBytesCompat(size) ?: return null
    val opcode = rest[0].toInt() and 0xFF
    val body = rest.copyOfRange(1, rest.size)
    return opcode to body
}

private fun InputStream.readNBytesCompat(n: Int): ByteArray? {
    val buffer = ByteArray(n)
    var offset = 0
    while (offset < n) {
        val read = read(buffer, offset, n - offset)
        if (read < 0) return null
        offset += read
    }
    return buffer
}
