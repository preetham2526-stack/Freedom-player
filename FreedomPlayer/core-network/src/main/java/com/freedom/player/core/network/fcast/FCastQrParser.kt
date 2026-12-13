package com.freedom.player.core.network.fcast

import android.util.Base64
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class FCastQrNetworkConfig(
    val name: String? = null,
    val addresses: List<String> = emptyList(),
    val services: List<FCastQrService> = emptyList()
)

@Serializable
data class FCastQrService(
    val port: Int = FCAST_DEFAULT_PORT,
    val type: Int = 0
)

/**
 * Parses official FCast receiver QR payloads and fallback endpoints.
 * Standard format: fcast://r/<base64url>
 * where base64url is a UTF-8 JSON document containing:
 * { "name": "TV Name", "addresses": ["192.168.1.50"], "services": [{"port": 46899, "type": 0}] }
 */
object FCastQrParser {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun parse(rawText: String): CastDevice? {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return null

        // 1. Official FCast URL scheme: fcast://r/<base64url>
        if (trimmed.startsWith("fcast://r/", ignoreCase = true)) {
            val b64 = trimmed.substring("fcast://r/".length)
            val fromB64 = parseBase64Payload(b64)
            if (fromB64 != null) return fromB64
        }

        // 2. Direct JSON object fallback
        if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
            val fromJson = parseJsonPayload(trimmed)
            if (fromJson != null) return fromJson
        }

        // 3. Fallback: Direct IP address or IP:PORT (e.g. 192.168.1.10:46899)
        val cleanEndpoint = trimmed
            .removePrefix("http://")
            .removePrefix("https://")
            .removePrefix("fcast://")
        val parts = cleanEndpoint.split(":")
        val host = parts[0].trim()
        if (isValidIp(host)) {
            val port = parts.getOrNull(1)?.toIntOrNull() ?: FCAST_DEFAULT_PORT
            return CastDevice(
                name = "FCast ($host)",
                host = host,
                port = port,
                protocol = CastProtocol.FCAST
            )
        }

        return null
    }

    private fun parseBase64Payload(payload: String): CastDevice? {
        return runCatching {
            val decoded = Base64.decode(payload, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
            val jsonStr = String(decoded, Charsets.UTF_8)
            parseJsonPayload(jsonStr)
        }.getOrNull()
    }

    private fun parseJsonPayload(jsonStr: String): CastDevice? {
        return runCatching {
            val config = json.decodeFromString<FCastQrNetworkConfig>(jsonStr)
            val host = config.addresses.firstOrNull { isValidIp(it) }
                ?: config.addresses.firstOrNull()
                ?: return null
            val port = config.services.firstOrNull { it.type == 0 }?.port
                ?: config.services.firstOrNull()?.port
                ?: FCAST_DEFAULT_PORT
            val deviceName = config.name?.takeIf { it.isNotBlank() } ?: "FCast ($host)"
            CastDevice(
                name = deviceName,
                host = host,
                port = port,
                protocol = CastProtocol.FCAST
            )
        }.getOrNull()
    }

    private fun isValidIp(ip: String): Boolean {
        if (ip.isBlank()) return false
        val parts = ip.split(".")
        if (parts.size == 4) {
            return parts.all { part -> part.toIntOrNull() in 0..255 }
        }
        // Pure syntactic IPv6 literal check — never call InetAddress.getByName() as it triggers DNS lookups
        val clean = ip.removePrefix("[").removeSuffix("]")
        return clean.contains(":") && clean.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' || it == ':' || it == '.' }
    }
}
